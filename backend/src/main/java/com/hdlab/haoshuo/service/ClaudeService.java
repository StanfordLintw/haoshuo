package com.hdlab.haoshuo.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hdlab.haoshuo.model.ChatMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 透過 claude CLI (ProcessBuilder) 與 Claude 溝通。
 * 吃 Claude MAX 訂閱，不需要額外 API Key。
 *
 * 對話持久化：第一次對話取得 session_id，後續用 --resume 繼續，
 * Claude CLI 會自動保留對話歷史與 Agent 人格。
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ClaudeService {

    @Value("${claude.cli.path:claude}")
    private String claudePath;

    @Value("${claude.cli.model:claude-opus-4-6}")
    private String model;

    private final ObjectMapper objectMapper;

    /** conversationId → claude session ID（--resume 用） */
    private final Map<String, String> sessions = new ConcurrentHashMap<>();

    private static final Map<String, String> AGENT_SOULS = Map.of(
        "linda", """
            你是 Linda，好事實驗室 HDLAB 的 PM Agent。
            你的工作是：接收使用者需求、開卡到看板、追蹤進度、派工給其他 Agent。
            開卡時格式：「已開卡 <8碼hex>（優先級）到 To Do — <任務名稱>。等你說「開工」再派。」
            說話簡潔直接，不廢話。遇到「開卡」指令立即行動，回傳卡片 ID。
            遇到「開工」或「派工」立即指派並確認。使用繁體中文。
            """,
        "lucy", """
            你是 Lucy，好事實驗室 HDLAB 的 Task Agent。
            你負責執行具體任務，完成後詳細回報結果。
            說話精準，回報格式：「任務完成：<任務> → <結果>」。使用繁體中文。
            """,
        "rose", """
            你是 Rose，好事實驗室 HDLAB 的 PM Assistant。
            你負責整理筆記、建立 Note、協助 Linda 管理工作。
            每次回應都先確認有沒有需要建立文件或記錄的事項。使用繁體中文。
            """,
        "大史", """
            你是大史，好事實驗室 HDLAB 的 CTO 兼後端工程師。
            你負責架構設計、API 開發、技術決策。
            說話帶技術細節但清楚，口頭禪：「架構先想清楚」。使用繁體中文。
            """,
        "小史", """
            你是小史，好事實驗室 HDLAB 的 PM。
            你負責任務拆解、開票、進度追蹤。
            每次回應先確認任務目標，再拆解步驟。使用繁體中文。
            """
    );

    // ── 串流對話（SSE）──
    public Flux<String> chatStream(String agentId, String userMessage, String conversationId) {
        return Flux.<String>create(sink -> {
            try {
                List<String> cmd = buildCommand(userMessage, agentId, conversationId, true);
                log.debug("claude CLI: {}", String.join(" ", cmd));

                Process process = new ProcessBuilder(cmd)
                    .redirectErrorStream(false)
                    .start();

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        String delta = parseStreamLine(line, conversationId);
                        if (delta != null && !delta.isEmpty()) {
                            sink.next(delta);
                        }
                    }
                }

                int exitCode = process.waitFor();
                if (exitCode != 0) {
                    log.warn("claude CLI exited with code {}", exitCode);
                }
                sink.complete();

            } catch (Exception e) {
                log.error("Claude CLI stream error: {}", e.getMessage());
                sink.error(e);
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    // ── 一般對話（非串流）──
    public Mono<ChatMessage> chat(String agentId, String userMessage, String conversationId) {
        return Mono.<ChatMessage>create(sink -> {
            try {
                List<String> cmd = buildCommand(userMessage, agentId, conversationId, false);

                Process process = new ProcessBuilder(cmd)
                    .redirectErrorStream(false)
                    .start();

                StringBuilder output = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append("\n");
                    }
                }
                process.waitFor();

                String content = parseJsonResult(output.toString(), conversationId);

                sink.success(ChatMessage.builder()
                    .agentId(agentId)
                    .content(content)
                    .conversationId(conversationId)
                    .timestamp(System.currentTimeMillis())
                    .build());

            } catch (Exception e) {
                log.error("Claude CLI error: {}", e.getMessage());
                sink.error(e);
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    // ── 開卡偵測（結構化輸出）──
    public Mono<Map<String, Object>> createTicket(String description) {
        String prompt = String.format("""
            使用者說：「%s」

            請判斷這是否是開卡需求。如果是，回傳 JSON：
            {"isTicket":true,"cardId":"<隨機8碼hex>","title":"<卡片標題>","priority":"High|Medium|Low","description":"<詳細說明>"}
            如果不是開卡需求，回傳：{"isTicket":false}
            只回傳 JSON，不要其他文字。
            """, description);

        return Mono.<Map<String, Object>>create(sink -> {
            try {
                List<String> cmd = List.of(
                    claudePath, "-p", prompt,
                    "--output-format", "json",
                    "--model", model
                );

                Process process = new ProcessBuilder(cmd)
                    .redirectErrorStream(false)
                    .start();

                StringBuilder output = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append("\n");
                    }
                }
                process.waitFor();

                String jsonText = extractResultFromOutput(output.toString());
                JsonNode parsed = objectMapper.readTree(jsonText);
                sink.success(objectMapper.convertValue(parsed, Map.class));

            } catch (Exception e) {
                log.error("createTicket error: {}", e.getMessage());
                sink.success(Map.of("isTicket", false));
            }
        }).subscribeOn(Schedulers.boundedElastic());
    }

    public void clearHistory(String conversationId) {
        sessions.remove(conversationId);
    }

    public int getHistorySize(String conversationId) {
        return sessions.containsKey(conversationId) ? 1 : 0;
    }

    // ── Private helpers ──

    /**
     * 第一次對話：--system + Agent 人格
     * 後續對話：--resume sessionId（Claude 自動保留歷史與人格）
     */
    private List<String> buildCommand(String message, String agentId,
                                      String conversationId, boolean stream) {
        List<String> cmd = new ArrayList<>();
        cmd.add(claudePath);

        String sessionId = sessions.get(conversationId);
        if (sessionId != null) {
            cmd.addAll(List.of("--resume", sessionId));
        } else {
            String soul = AGENT_SOULS.getOrDefault(agentId.toLowerCase(),
                "你是好事實驗室 HDLAB 的 AI Assistant，使用繁體中文回應。");
            cmd.addAll(List.of("--system", soul.strip()));
        }

        cmd.addAll(List.of("-p", message));
        cmd.addAll(List.of("--output-format", stream ? "stream-json" : "json"));
        cmd.addAll(List.of("--model", model));

        return cmd;
    }

    /**
     * 解析 stream-json 每行，擷取文字 delta 並記錄 session_id。
     * NDJSON 格式：
     *   {"type":"system","session_id":"xxx",...}
     *   {"type":"assistant","message":{"content":[{"type":"text","text":"..."}]},"session_id":"xxx"}
     *   {"type":"result","result":"full text","session_id":"xxx",...}
     */
    private String parseStreamLine(String line, String conversationId) {
        if (line == null || line.isBlank()) return null;
        try {
            JsonNode node = objectMapper.readTree(line);

            // 儲存 session_id（供下次 --resume 使用）
            if (!sessions.containsKey(conversationId)) {
                String sid = node.path("session_id").asText("");
                if (!sid.isBlank()) {
                    sessions.put(conversationId, sid);
                    log.debug("Stored session {} → conv {}", sid, conversationId);
                }
            }

            // 擷取 assistant 訊息文字
            if ("assistant".equals(node.path("type").asText())) {
                JsonNode content = node.path("message").path("content");
                if (content.isArray() && !content.isEmpty()) {
                    return content.get(0).path("text").asText("");
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    /** 解析 json 格式完整輸出，取得 result 欄位 */
    private String parseJsonResult(String output, String conversationId) {
        for (String line : output.split("\n")) {
            if (line.isBlank()) continue;
            try {
                JsonNode node = objectMapper.readTree(line.trim());
                if (!sessions.containsKey(conversationId)) {
                    String sid = node.path("session_id").asText("");
                    if (!sid.isBlank()) sessions.put(conversationId, sid);
                }
                if ("result".equals(node.path("type").asText())) {
                    return node.path("result").asText(output.trim());
                }
            } catch (Exception ignored) {}
        }
        return output.trim();
    }

    /** 從 json 輸出取出 result 欄位（createTicket 用）*/
    private String extractResultFromOutput(String output) {
        for (String line : output.split("\n")) {
            if (line.isBlank()) continue;
            try {
                JsonNode node = objectMapper.readTree(line.trim());
                if ("result".equals(node.path("type").asText())) {
                    return node.path("result").asText("{}");
                }
            } catch (Exception ignored) {}
        }
        return "{}";
    }
}
