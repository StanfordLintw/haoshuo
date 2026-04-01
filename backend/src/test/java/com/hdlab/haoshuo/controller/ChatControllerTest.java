package com.hdlab.haoshuo.controller;

import com.hdlab.haoshuo.model.ChatMessage;
import com.hdlab.haoshuo.service.ClaudeService;
import com.hdlab.haoshuo.service.KanbanService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * ChatController 切片測試。
 * 只載入 WebFlux 相關 Bean，ClaudeService / KanbanService 均為 MockBean。
 */
@WebFluxTest(ChatController.class)
class ChatControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private ClaudeService claudeService;

    @MockBean
    private KanbanService kanbanService;

    // ── POST /api/chat/message ──────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/chat/message：正常訊息應回傳 200 與 ChatMessage JSON")
    void sendMessage_withValidMessage_shouldReturn200AndChatMessageJson() {
        ChatMessage fakeResponse = ChatMessage.builder()
            .agentId("linda")
            .content("我收到了你的訊息")
            .conversationId("conv-001")
            .timestamp(1_700_000_000_000L)
            .build();

        given(claudeService.chat(eq("linda"), eq("你好"), anyString()))
            .willReturn(Mono.just(fakeResponse));

        webTestClient.post()
            .uri("/api/chat/message")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of(
                "agentId", "linda",
                "message", "你好",
                "conversationId", "conv-001"
            ))
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.APPLICATION_JSON)
            .expectBody()
            .jsonPath("$.agentId").isEqualTo("linda")
            .jsonPath("$.content").isEqualTo("我收到了你的訊息")
            .jsonPath("$.conversationId").isEqualTo("conv-001");
    }

    @Test
    @DisplayName("POST /api/chat/message：message 為 null 時應回傳 400 BadRequest")
    void sendMessage_withNullMessage_shouldReturn400() {
        webTestClient.post()
            .uri("/api/chat/message")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("agentId", "linda"))
            .exchange()
            .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("POST /api/chat/message：message 為空白時應回傳 400 BadRequest")
    void sendMessage_withBlankMessage_shouldReturn400() {
        webTestClient.post()
            .uri("/api/chat/message")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("agentId", "linda", "message", "   "))
            .exchange()
            .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("POST /api/chat/message：未指定 agentId 時應 fallback 為 linda")
    void sendMessage_withoutAgentId_shouldDefaultToLinda() {
        ChatMessage fakeResponse = ChatMessage.builder()
            .agentId("linda")
            .content("預設 Agent 回應")
            .conversationId("conv-002")
            .timestamp(System.currentTimeMillis())
            .build();

        given(claudeService.chat(eq("linda"), anyString(), anyString()))
            .willReturn(Mono.just(fakeResponse));

        webTestClient.post()
            .uri("/api/chat/message")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("message", "你好"))
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.agentId").isEqualTo("linda");
    }

    @Test
    @DisplayName("POST /api/chat/message：訊息含「開卡」時，應呼叫 createTicket 並嘗試加入看板")
    void sendMessage_withTicketKeyword_shouldInvokeCreateTicket() {
        ChatMessage fakeResponse = ChatMessage.builder()
            .agentId("linda")
            .content("已開卡")
            .conversationId("conv-ticket")
            .timestamp(System.currentTimeMillis())
            .build();

        Map<String, Object> fakeTicket = Map.of(
            "isTicket", true,
            "cardId", "abcd1234",
            "title", "新功能需求",
            "priority", "High"
        );

        given(claudeService.chat(anyString(), contains("開卡"), anyString()))
            .willReturn(Mono.just(fakeResponse));
        given(claudeService.createTicket(anyString()))
            .willReturn(Mono.just(fakeTicket));
        given(kanbanService.addCard(anyString(), anyString(), anyString(), anyString()))
            .willReturn(KanbanService.KanbanCard.builder()
                .id("abcd1234").title("新功能需求").priority("High")
                .status(KanbanService.COL_TODO).build());

        webTestClient.post()
            .uri("/api/chat/message")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("message", "請開卡：新功能需求", "agentId", "linda"))
            .exchange()
            .expectStatus().isOk();

        verify(claudeService).createTicket(contains("開卡"));
        verify(kanbanService).addCard(eq("abcd1234"), eq("新功能需求"), eq("High"), eq("To Do"));
    }

    // ── POST /api/chat/stream ──────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/chat/stream：應回傳 200 且 Content-Type 為 text/event-stream")
    void streamMessage_shouldReturn200WithSseContentType() {
        given(claudeService.chatStream(anyString(), anyString(), anyString()))
            .willReturn(Flux.just("Hello", ", World"));

        webTestClient.post()
            .uri("/api/chat/stream")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("message", "開始串流", "agentId", "linda"))
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM);
    }

    @Test
    @DisplayName("POST /api/chat/stream：Flux 每個 delta 應被包成 'data: ...' 格式，並以 [DONE] 結尾")
    void streamMessage_shouldWrapDeltasInSseFormat() {
        given(claudeService.chatStream(anyString(), anyString(), anyString()))
            .willReturn(Flux.just("片段A", "片段B"));

        String body = webTestClient.post()
            .uri("/api/chat/stream")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("message", "test", "agentId", "linda"))
            .exchange()
            .expectStatus().isOk()
            .returnResult(String.class)
            .getResponseBody()
            .reduce("", String::concat)
            .block();

        assertThat(body).contains("data: 片段A");
        assertThat(body).contains("data: 片段B");
        assertThat(body).contains("data: [DONE]");
    }

    // ── DELETE /api/chat/history/{conversationId} ──────────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /api/chat/history/{conversationId}：應回傳 200 與 status=cleared")
    void clearHistory_shouldReturn200AndClearedStatus() {
        webTestClient.delete()
            .uri("/api/chat/history/conv-to-clear")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.status").isEqualTo("cleared")
            .jsonPath("$.conversationId").isEqualTo("conv-to-clear");

        verify(claudeService).clearHistory("conv-to-clear");
    }

    // ── GET /api/chat/status/{conversationId} ──────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/chat/status/{conversationId}：有歷史時應回傳 200 與 active=true")
    void getStatus_withActiveSession_shouldReturn200AndActiveTrue() {
        given(claudeService.getHistorySize("conv-active")).willReturn(1);

        webTestClient.get()
            .uri("/api/chat/status/conv-active")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.conversationId").isEqualTo("conv-active")
            .jsonPath("$.messageCount").isEqualTo(1)
            .jsonPath("$.active").isEqualTo(true);
    }

    @Test
    @DisplayName("GET /api/chat/status/{conversationId}：無歷史時應回傳 200 與 active=false")
    void getStatus_withNoSession_shouldReturn200AndActiveFalse() {
        given(claudeService.getHistorySize("conv-new")).willReturn(0);

        webTestClient.get()
            .uri("/api/chat/status/conv-new")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.conversationId").isEqualTo("conv-new")
            .jsonPath("$.messageCount").isEqualTo(0)
            .jsonPath("$.active").isEqualTo(false);
    }

    @Test
    @DisplayName("GET /api/chat/status/{conversationId}：應包含 conversationId 欄位")
    void getStatus_shouldIncludeConversationIdField() {
        given(claudeService.getHistorySize(anyString())).willReturn(0);

        webTestClient.get()
            .uri("/api/chat/status/my-conv-id")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.conversationId").isEqualTo("my-conv-id");
    }
}
