package com.hdlab.haoshuo.service;

import com.hdlab.haoshuo.service.KanbanService.KanbanCard;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

/**
 * KanbanService 純邏輯測試。
 * SimpMessagingTemplate mock 掉，只驗商業邏輯。
 */
@ExtendWith(MockitoExtension.class)
class KanbanServiceTest {

    @Mock
    private SimpMessagingTemplate messagingTemplate;

    private KanbanService kanbanService;

    @BeforeEach
    void setUp() {
        kanbanService = new KanbanService(messagingTemplate);
    }

    // ── addCard ──────────────────────────────────────────────────

    @Test
    @DisplayName("addCard：建立卡片並回傳，id/title/priority 應與傳入值相同")
    void addCard_shouldCreateCardAndReturnIt() {
        KanbanCard card = kanbanService.addCard("abc12345", "修 Bug", "High", KanbanService.COL_TODO);

        assertThat(card).isNotNull();
        assertThat(card.getId()).isEqualTo("abc12345");
        assertThat(card.getTitle()).isEqualTo("修 Bug");
        assertThat(card.getPriority()).isEqualTo("High");
    }

    @Test
    @DisplayName("addCard：status 正確傳入時，卡片應放到指定欄")
    void addCard_shouldPlaceCardInRequestedColumn() {
        KanbanCard card = kanbanService.addCard("id001", "設計稿", "Medium", KanbanService.COL_IN_PROGRESS);

        assertThat(card.getStatus()).isEqualTo(KanbanService.COL_IN_PROGRESS);
    }

    @Test
    @DisplayName("addCard：status 為非法值時，應 fallback 到 To Do")
    void addCard_withInvalidStatus_shouldFallbackToToDo() {
        KanbanCard card = kanbanService.addCard("id002", "測試卡", "Low", "UNKNOWN_STATUS");

        assertThat(card.getStatus()).isEqualTo(KanbanService.COL_TODO);
    }

    @Test
    @DisplayName("addCard：priority=High 時，卡片 priority 欄位應為 High")
    void addCard_withHighPriority_shouldSetPriorityCorrectly() {
        KanbanCard card = kanbanService.addCard("id003", "緊急需求", "High", KanbanService.COL_TODO);

        assertThat(card.getPriority()).isEqualTo("High");
    }

    @Test
    @DisplayName("addCard：createdAt 應為正數（Unix ms）")
    void addCard_shouldSetCreatedAtToCurrentTime() {
        long before = System.currentTimeMillis();
        KanbanCard card = kanbanService.addCard("id004", "時間測試", "Low", KanbanService.COL_TODO);
        long after = System.currentTimeMillis();

        assertThat(card.getCreatedAt()).isBetween(before, after);
    }

    // ── getBoard ──────────────────────────────────────────────────

    @Test
    @DisplayName("getBoard：空看板應回傳三個欄（To Do, In Progress, Done），每欄為空 list")
    void getBoard_emptyBoard_shouldReturnEmptyLists() {
        Map<String, List<KanbanCard>> board = kanbanService.getBoard();

        assertThat(board).containsKeys(
            KanbanService.COL_TODO,
            KanbanService.COL_IN_PROGRESS,
            KanbanService.COL_DONE
        );
        assertThat(board.get(KanbanService.COL_TODO)).isEmpty();
        assertThat(board.get(KanbanService.COL_IN_PROGRESS)).isEmpty();
        assertThat(board.get(KanbanService.COL_DONE)).isEmpty();
    }

    @Test
    @DisplayName("getBoard：無論有沒有卡片，都應回傳三個欄位")
    void getBoard_shouldReturnThreeColumns() {
        kanbanService.addCard("x1", "任務A", "High", KanbanService.COL_TODO);

        Map<String, List<KanbanCard>> board = kanbanService.getBoard();

        assertThat(board).hasSize(3);
        assertThat(board).containsKeys(
            KanbanService.COL_TODO,
            KanbanService.COL_IN_PROGRESS,
            KanbanService.COL_DONE
        );
    }

    @Test
    @DisplayName("getBoard：卡片應依 status 分組到對應欄")
    void getBoard_shouldGroupCardsByStatus() {
        kanbanService.addCard("t1", "ToDo卡", "Low", KanbanService.COL_TODO);
        kanbanService.addCard("t2", "進行中卡", "Medium", KanbanService.COL_IN_PROGRESS);
        kanbanService.addCard("t3", "完成卡", "High", KanbanService.COL_DONE);

        Map<String, List<KanbanCard>> board = kanbanService.getBoard();

        assertThat(board.get(KanbanService.COL_TODO)).hasSize(1)
            .extracting(KanbanCard::getId).containsExactly("t1");
        assertThat(board.get(KanbanService.COL_IN_PROGRESS)).hasSize(1)
            .extracting(KanbanCard::getId).containsExactly("t2");
        assertThat(board.get(KanbanService.COL_DONE)).hasSize(1)
            .extracting(KanbanCard::getId).containsExactly("t3");
    }

    // ── moveCard ──────────────────────────────────────────────────

    @Test
    @DisplayName("moveCard：應將卡片 status 更新到新欄位並回傳更新後的卡片")
    void moveCard_shouldChangeCardStatus() {
        kanbanService.addCard("mv1", "要移動的卡", "Medium", KanbanService.COL_TODO);

        KanbanCard updated = kanbanService.moveCard("mv1", KanbanService.COL_IN_PROGRESS);

        assertThat(updated.getStatus()).isEqualTo(KanbanService.COL_IN_PROGRESS);
        assertThat(updated.getId()).isEqualTo("mv1");
    }

    @Test
    @DisplayName("moveCard：目標 status 非法時，應拋出 IllegalArgumentException")
    void moveCard_withInvalidStatus_shouldThrowIllegalArgumentException() {
        kanbanService.addCard("mv2", "卡片", "Low", KanbanService.COL_TODO);

        assertThatThrownBy(() -> kanbanService.moveCard("mv2", "INVALID"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Invalid status");
    }

    @Test
    @DisplayName("moveCard：卡片 id 不存在時，應拋出 IllegalArgumentException")
    void moveCard_withNonExistentId_shouldThrowIllegalArgumentException() {
        assertThatThrownBy(() -> kanbanService.moveCard("GHOST", KanbanService.COL_DONE))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Card not found");
    }

    // ── deleteCard ──────────────────────────────────────────────────

    @Test
    @DisplayName("deleteCard：成功刪除已存在的卡片，應回傳 true 且卡片從 board 消失")
    void deleteCard_shouldRemoveCard() {
        kanbanService.addCard("del1", "要刪除的卡", "Low", KanbanService.COL_TODO);

        boolean result = kanbanService.deleteCard("del1");

        assertThat(result).isTrue();
        assertThat(kanbanService.getCard("del1")).isNull();
    }

    @Test
    @DisplayName("deleteCard：id 不存在時，應回傳 false 且不拋例外")
    void deleteCard_withNonExistentId_shouldReturnFalse() {
        boolean result = kanbanService.deleteCard("NONEXISTENT");

        assertThat(result).isFalse();
    }

    // ── getCard ──────────────────────────────────────────────────

    @Test
    @DisplayName("getCard：取得已存在的卡片，內容應與新增時相同")
    void getCard_shouldReturnCorrectCard() {
        kanbanService.addCard("gc1", "單卡測試", "High", KanbanService.COL_DONE);

        KanbanCard card = kanbanService.getCard("gc1");

        assertThat(card).isNotNull();
        assertThat(card.getTitle()).isEqualTo("單卡測試");
        assertThat(card.getStatus()).isEqualTo(KanbanService.COL_DONE);
    }

    @Test
    @DisplayName("getCard：id 不存在時，應回傳 null")
    void getCard_withNonExistentId_shouldReturnNull() {
        KanbanCard card = kanbanService.getCard("NO_SUCH_ID");

        assertThat(card).isNull();
    }
}
