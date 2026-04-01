package com.hdlab.haoshuo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

import static org.assertj.core.api.Assertions.*;

/**
 * ClaudeService 測試。
 *
 * 分兩部分：
 *   A. 透過 ReflectionTestUtils 測 private parsing 方法（不需要真實 claude CLI）
 *   B. 用 echo 模擬 CLI（僅 Linux 環境執行）
 */
@ExtendWith(MockitoExtension.class)
class ClaudeServiceTest {

    private ClaudeService claudeService;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        claudeService = new ClaudeService(objectMapper);
        // 設定 claudePath / model 預設值（模擬 @Value 注入）
        ReflectionTestUtils.setField(claudeService, "claudePath", "claude");
        ReflectionTestUtils.setField(claudeService, "model", "claude-opus-4-6");
    }

    // ── A. Private method 測試（透過 ReflectionTestUtils）──

    @Test
    @DisplayName("parseStreamLine：type=assistant 時應回傳 content[0].text 的文字")
    void parseStreamLine_withAssistantType_shouldReturnTextContent() {
        String json = """
            {"type":"assistant","session_id":"sess-abc",
             "message":{"content":[{"type":"text","text":"哈囉，我是 Linda"}]}}
            """;

        String result = invokeParseStreamLine(json, "conv-1");

        assertThat(result).isEqualTo("哈囉，我是 Linda");
    }

    @Test
    @DisplayName("parseStreamLine：type=system 且含 session_id 時，應儲存 sessionId 並回傳 null")
    void parseStreamLine_withSystemType_shouldStoreSessionId() {
        String json = """
            {"type":"system","session_id":"sess-system-999","init":true}
            """;

        String result = invokeParseStreamLine(json, "conv-store");

        // type 非 assistant，不回傳文字
        assertThat(result).isNull();

        // sessions map 應已記錄
        @SuppressWarnings("unchecked")
        java.util.Map<String, String> sessions =
            (java.util.Map<String, String>) ReflectionTestUtils.getField(claudeService, "sessions");
        assertThat(sessions).containsEntry("conv-store", "sess-system-999");
    }

    @Test
    @DisplayName("parseStreamLine：type=result 時，不是 assistant，應回傳 null")
    void parseStreamLine_withResultType_shouldReturnNull() {
        String json = """
            {"type":"result","result":"完整文字","session_id":"sess-xyz"}
            """;

        String result = invokeParseStreamLine(json, "conv-r");

        assertThat(result).isNull();
    }

    @Test
    @DisplayName("parseStreamLine：非法 JSON 時，應靜默回傳 null 不拋例外")
    void parseStreamLine_withInvalidJson_shouldReturnNull() {
        String badJson = "這不是 JSON !!!";

        assertThatCode(() -> {
            String result = invokeParseStreamLine(badJson, "conv-bad");
            assertThat(result).isNull();
        }).doesNotThrowAnyException();
    }

    @Test
    @DisplayName("parseStreamLine：null 或空行輸入，應回傳 null")
    void parseStreamLine_withNullOrBlank_shouldReturnNull() {
        assertThat(invokeParseStreamLine(null, "conv-null")).isNull();
        assertThat(invokeParseStreamLine("", "conv-blank")).isNull();
        assertThat(invokeParseStreamLine("   ", "conv-spaces")).isNull();
    }

    @Test
    @DisplayName("parseJsonResult：type=result 的行存在時，應回傳 result 欄位文字")
    void parseJsonResult_withResultType_shouldReturnResultText() {
        String output = """
            {"type":"system","session_id":"s1"}
            {"type":"assistant","message":{"content":[{"type":"text","text":"中間段"}]}}
            {"type":"result","result":"最終回應","session_id":"s1"}
            """;

        String result = invokeParseJsonResult(output, "conv-pr");

        assertThat(result).isEqualTo("最終回應");
    }

    @Test
    @DisplayName("parseJsonResult：無 type=result 行時，應回傳整段 output 的 trim 值")
    void parseJsonResult_withNoResultLine_shouldReturnTrimmedOutput() {
        // 全是非 result 行
        String output = "這是純文字輸出\n沒有 JSON\n";

        String result = invokeParseJsonResult(output, "conv-notrimmed");

        // 解析失敗時 fallback 到 output.trim()
        assertThat(result).isEqualTo("這是純文字輸出\n沒有 JSON");
    }

    @Test
    @DisplayName("extractResultFromOutput：找到 type=result 行時，應回傳 result 欄位")
    void extractResultFromOutput_shouldReturnJsonFromResultLine() {
        String output = """
            {"type":"system","session_id":"s2"}
            {"type":"result","result":"{\\"isTicket\\":true}","session_id":"s2"}
            """;

        String result = invokeExtractResultFromOutput(output);

        assertThat(result).isEqualTo("{\"isTicket\":true}");
    }

    @Test
    @DisplayName("extractResultFromOutput：無 type=result 行時，應回傳 '{}'")
    void extractResultFromOutput_withNoResultLine_shouldReturnEmptyJson() {
        String output = "純文字，沒有 JSON\n";

        String result = invokeExtractResultFromOutput(output);

        assertThat(result).isEqualTo("{}");
    }

    // ── B. 用真實 echo CLI 模擬（僅 Linux）──

    @Test
    @EnabledOnOs(OS.LINUX)
    @DisplayName("chatStream（Linux only）：用 echo 模擬 CLI，Flux 應能接收到 delta")
    void chatStream_withEchoCli_shouldReturnDelta() throws Exception {
        // 建立一個臨時 shell script，echo 合法的 stream-json
        java.nio.file.Path scriptFile = java.nio.file.Files.createTempFile("fake-claude", ".sh");
        String scriptContent = """
            #!/bin/bash
            echo '{"type":"system","session_id":"test-session-001"}'
            echo '{"type":"assistant","session_id":"test-session-001","message":{"content":[{"type":"text","text":"Hello from echo"}]}}'
            echo '{"type":"result","result":"Hello from echo","session_id":"test-session-001"}'
            """;
        java.nio.file.Files.writeString(scriptFile, scriptContent);
        scriptFile.toFile().setExecutable(true);

        // 把 claudePath 替換為我們的 script
        ReflectionTestUtils.setField(claudeService, "claudePath", scriptFile.toAbsolutePath().toString());

        Flux<String> flux = claudeService.chatStream("linda", "test", "conv-echo");

        StepVerifier.create(flux)
            .expectNext("Hello from echo")
            .verifyComplete();

        // 清理
        java.nio.file.Files.deleteIfExists(scriptFile);
    }

    // ── clearHistory / getHistorySize ──

    @Test
    @DisplayName("clearHistory：清除後 getHistorySize 應回傳 0")
    void clearHistory_shouldRemoveSession() {
        // 先手動塞入一個 session
        @SuppressWarnings("unchecked")
        java.util.Map<String, String> sessions =
            (java.util.Map<String, String>) ReflectionTestUtils.getField(claudeService, "sessions");
        sessions.put("conv-clear", "sess-to-clear");

        assertThat(claudeService.getHistorySize("conv-clear")).isEqualTo(1);

        claudeService.clearHistory("conv-clear");

        assertThat(claudeService.getHistorySize("conv-clear")).isEqualTo(0);
    }

    @Test
    @DisplayName("getHistorySize：從未對話的 conversationId，應回傳 0")
    void getHistorySize_forUnknownConversation_shouldReturnZero() {
        assertThat(claudeService.getHistorySize("unknown-conv")).isEqualTo(0);
    }

    // ── Helper methods（透過 Reflection 呼叫 private）──

    private String invokeParseStreamLine(String line, String conversationId) {
        return ReflectionTestUtils.invokeMethod(claudeService, "parseStreamLine", line, conversationId);
    }

    private String invokeParseJsonResult(String output, String conversationId) {
        return ReflectionTestUtils.invokeMethod(claudeService, "parseJsonResult", output, conversationId);
    }

    private String invokeExtractResultFromOutput(String output) {
        return ReflectionTestUtils.invokeMethod(claudeService, "extractResultFromOutput", output);
    }
}
