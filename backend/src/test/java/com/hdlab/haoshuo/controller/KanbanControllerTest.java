package com.hdlab.haoshuo.controller;

import com.hdlab.haoshuo.service.KanbanService;
import com.hdlab.haoshuo.service.KanbanService.KanbanCard;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.reactive.WebFluxTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

/**
 * KanbanController 切片測試。
 * 只載入 WebFlux 相關 Bean，KanbanService 用 MockBean 替換。
 */
@WebFluxTest(KanbanController.class)
class KanbanControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockBean
    private KanbanService kanbanService;

    // ── GET /api/kanban ──────────────────────────────────────────────────

    @Test
    @DisplayName("GET /api/kanban：應回傳 200 與三欄看板 JSON")
    void getBoard_shouldReturn200AndBoardJson() {
        KanbanCard card = KanbanCard.builder()
            .id("abc12345")
            .title("測試卡片")
            .priority("High")
            .status(KanbanService.COL_TODO)
            .createdAt(1_700_000_000_000L)
            .build();

        Map<String, List<KanbanCard>> fakeBoard = Map.of(
            KanbanService.COL_TODO,        List.of(card),
            KanbanService.COL_IN_PROGRESS, List.of(),
            KanbanService.COL_DONE,        List.of()
        );

        given(kanbanService.getBoard()).willReturn(fakeBoard);

        webTestClient.get()
            .uri("/api/kanban")
            .accept(MediaType.APPLICATION_JSON)
            .exchange()
            .expectStatus().isOk()
            .expectHeader().contentType(MediaType.APPLICATION_JSON)
            .expectBody()
            .jsonPath("$['To Do'][0].id").isEqualTo("abc12345")
            .jsonPath("$['To Do'][0].title").isEqualTo("測試卡片")
            .jsonPath("$['In Progress']").isArray()
            .jsonPath("$['Done']").isArray();
    }

    @Test
    @DisplayName("GET /api/kanban：空看板時應回傳三個空陣列欄位")
    void getBoard_emptyBoard_shouldReturnThreeEmptyColumns() {
        given(kanbanService.getBoard()).willReturn(Map.of(
            KanbanService.COL_TODO,        List.of(),
            KanbanService.COL_IN_PROGRESS, List.of(),
            KanbanService.COL_DONE,        List.of()
        ));

        webTestClient.get()
            .uri("/api/kanban")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$['To Do']").isArray()
            .jsonPath("$['In Progress']").isArray()
            .jsonPath("$['Done']").isArray();
    }

    // ── POST /api/kanban/cards ──────────────────────────────────────────────────

    @Test
    @DisplayName("POST /api/kanban/cards：有效 body 應回傳 200 與新建卡片 JSON")
    void addCard_withValidBody_shouldReturn200AndCardJson() {
        KanbanCard newCard = KanbanCard.builder()
            .id("new00001")
            .title("新任務")
            .priority("Medium")
            .status(KanbanService.COL_TODO)
            .createdAt(System.currentTimeMillis())
            .build();

        given(kanbanService.addCard(anyString(), eq("新任務"), eq("Medium"), eq(KanbanService.COL_TODO)))
            .willReturn(newCard);

        webTestClient.post()
            .uri("/api/kanban/cards")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("title", "新任務", "priority", "Medium"))
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.title").isEqualTo("新任務")
            .jsonPath("$.priority").isEqualTo("Medium")
            .jsonPath("$.status").isEqualTo(KanbanService.COL_TODO);
    }

    @Test
    @DisplayName("POST /api/kanban/cards：title 缺失時應回傳 400 BadRequest")
    void addCard_withMissingTitle_shouldReturn400() {
        webTestClient.post()
            .uri("/api/kanban/cards")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("priority", "Low"))
            .exchange()
            .expectStatus().isBadRequest()
            .expectBody()
            .jsonPath("$.error").isEqualTo("title is required");
    }

    @Test
    @DisplayName("POST /api/kanban/cards：title 為空白時應回傳 400 BadRequest")
    void addCard_withBlankTitle_shouldReturn400() {
        webTestClient.post()
            .uri("/api/kanban/cards")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("title", "   "))
            .exchange()
            .expectStatus().isBadRequest();
    }

    // ── PUT /api/kanban/cards/{id}/move ──────────────────────────────────────────────────

    @Test
    @DisplayName("PUT /api/kanban/cards/{id}/move：成功移動應回傳 200 與更新後的卡片")
    void moveCard_shouldReturn200AndUpdatedCard() {
        KanbanCard movedCard = KanbanCard.builder()
            .id("mv001")
            .title("移動的卡")
            .priority("High")
            .status(KanbanService.COL_IN_PROGRESS)
            .createdAt(1_700_000_000_000L)
            .build();

        given(kanbanService.moveCard("mv001", KanbanService.COL_IN_PROGRESS))
            .willReturn(movedCard);

        webTestClient.put()
            .uri("/api/kanban/cards/mv001/move")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("status", KanbanService.COL_IN_PROGRESS))
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.id").isEqualTo("mv001")
            .jsonPath("$.status").isEqualTo(KanbanService.COL_IN_PROGRESS);
    }

    @Test
    @DisplayName("PUT /api/kanban/cards/{id}/move：status 缺失時應回傳 400")
    void moveCard_withMissingStatus_shouldReturn400() {
        webTestClient.put()
            .uri("/api/kanban/cards/mv001/move")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of())
            .exchange()
            .expectStatus().isBadRequest()
            .expectBody()
            .jsonPath("$.error").isEqualTo("status is required");
    }

    @Test
    @DisplayName("PUT /api/kanban/cards/{id}/move：service 拋 IllegalArgumentException 時應回傳 400")
    void moveCard_whenServiceThrows_shouldReturn400() {
        given(kanbanService.moveCard(eq("ghost"), anyString()))
            .willThrow(new IllegalArgumentException("Card not found: ghost"));

        webTestClient.put()
            .uri("/api/kanban/cards/ghost/move")
            .contentType(MediaType.APPLICATION_JSON)
            .bodyValue(Map.of("status", KanbanService.COL_DONE))
            .exchange()
            .expectStatus().isBadRequest()
            .expectBody()
            .jsonPath("$.error").value(s -> org.assertj.core.api.Assertions.assertThat(s.toString())
                .contains("Card not found"));
    }

    // ── DELETE /api/kanban/cards/{id} ──────────────────────────────────────────────────

    @Test
    @DisplayName("DELETE /api/kanban/cards/{id}：卡片存在時應回傳 200 與 deleted=true")
    void deleteCard_existingCard_shouldReturn200AndDeletedTrue() {
        given(kanbanService.deleteCard("del001")).willReturn(true);

        webTestClient.delete()
            .uri("/api/kanban/cards/del001")
            .exchange()
            .expectStatus().isOk()
            .expectBody()
            .jsonPath("$.deleted").isEqualTo(true)
            .jsonPath("$.id").isEqualTo("del001");
    }

    @Test
    @DisplayName("DELETE /api/kanban/cards/{id}：卡片不存在時應回傳 404 與 deleted=false")
    void deleteCard_nonExistentCard_shouldReturn404() {
        given(kanbanService.deleteCard("ghost")).willReturn(false);

        webTestClient.delete()
            .uri("/api/kanban/cards/ghost")
            .exchange()
            .expectStatus().isNotFound()
            .expectBody()
            .jsonPath("$.deleted").isEqualTo(false);
    }
}
