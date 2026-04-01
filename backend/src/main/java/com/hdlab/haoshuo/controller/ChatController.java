package com.hdlab.haoshuo.controller;

import com.hdlab.haoshuo.model.ChatMessage;
import com.hdlab.haoshuo.service.ClaudeService;
import com.hdlab.haoshuo.service.KanbanService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class ChatController {

    private final ClaudeService claudeService;
    private final KanbanService kanbanService;

    /**
     * 一般對話（非串流）
     * POST /api/chat/message
     */
    @PostMapping("/message")
    public Mono<ResponseEntity<ChatMessage>> sendMessage(@RequestBody Map<String, String> req) {
        String agentId = req.getOrDefault("agentId", "linda");
        String message = req.get("message");
        String conversationId = req.getOrDefault("conversationId", UUID.randomUUID().toString());

        if (message == null || message.isBlank()) {
            return Mono.just(ResponseEntity.badRequest().build());
        }

        return claudeService.chat(agentId, message, conversationId)
            .flatMap(chatMsg -> {
                // 自動偵測開卡需求
                if (message.contains("開卡") || message.contains("開票")) {
                    return claudeService.createTicket(message)
                        .flatMap(ticketData -> {
                            if (Boolean.TRUE.equals(ticketData.get("isTicket"))) {
                                String cardId  = (String) ticketData.get("cardId");
                                String title   = (String) ticketData.get("title");
                                String priority = (String) ticketData.get("priority");

                                // 加入看板
                                kanbanService.addCard(cardId, title, priority, "To Do");

                                chatMsg.setTicket(true);
                                chatMsg.setTicketRef(ChatMessage.TicketRef.builder()
                                    .cardId(cardId)
                                    .title(title)
                                    .priority(priority)
                                    .build());
                            }
                            return Mono.just(ResponseEntity.ok(chatMsg));
                        });
                }
                return Mono.just(ResponseEntity.ok(chatMsg));
            })
            .doOnError(e -> log.error("Chat error: {}", e.getMessage()));
    }

    /**
     * 串流對話（SSE）
     * POST /api/chat/stream
     * 前端用 EventSource 或 fetch+ReadableStream 接收
     */
    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamMessage(@RequestBody Map<String, String> req) {
        String agentId = req.getOrDefault("agentId", "linda");
        String message = req.get("message");
        String conversationId = req.getOrDefault("conversationId", UUID.randomUUID().toString());

        return claudeService.chatStream(agentId, message, conversationId)
            .map(delta -> "data: " + delta + "\n\n")
            .concatWith(Flux.just("data: [DONE]\n\n"))
            .doOnError(e -> log.error("Stream error: {}", e.getMessage()));
    }

    /**
     * 清除對話歷史
     * DELETE /api/chat/history/{conversationId}
     */
    @DeleteMapping("/history/{conversationId}")
    public ResponseEntity<Map<String, String>> clearHistory(@PathVariable String conversationId) {
        claudeService.clearHistory(conversationId);
        return ResponseEntity.ok(Map.of("status", "cleared", "conversationId", conversationId));
    }

    /**
     * 查詢對話狀態
     * GET /api/chat/status/{conversationId}
     */
    @GetMapping("/status/{conversationId}")
    public ResponseEntity<Map<String, Object>> getStatus(@PathVariable String conversationId) {
        int historySize = claudeService.getHistorySize(conversationId);
        return ResponseEntity.ok(Map.of(
            "conversationId", conversationId,
            "messageCount", historySize,
            "active", historySize > 0
        ));
    }
}
