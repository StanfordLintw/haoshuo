package com.hdlab.haoshuo.service;

import lombok.Builder;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * In-memory 看板服務。
 * 使用 ConcurrentHashMap 支援多執行緒並發存取。
 * 每次變動後透過 SimpMessagingTemplate 廣播最新看板狀態。
 */
@Service
@Slf4j
public class KanbanService {

    public static final String COL_TODO        = "To Do";
    public static final String COL_IN_PROGRESS = "In Progress";
    public static final String COL_DONE        = "Done";

    private static final String TOPIC_KANBAN = "/topic/kanban";

    private final Map<String, KanbanCard> cards = new ConcurrentHashMap<>();
    private final SimpMessagingTemplate messagingTemplate;

    public KanbanService(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    // ── 新增卡片 ──
    public KanbanCard addCard(String id, String title, String priority, String status) {
        String resolvedStatus = isValidStatus(status) ? status : COL_TODO;
        KanbanCard card = KanbanCard.builder()
            .id(id)
            .title(title)
            .priority(priority)
            .status(resolvedStatus)
            .createdAt(Instant.now().toEpochMilli())
            .build();
        cards.put(id, card);
        log.info("Kanban card added: {} [{}] -> {}", id, priority, resolvedStatus);
        messagingTemplate.convertAndSend(TOPIC_KANBAN, getBoard());
        return card;
    }

    // ── 移動卡片狀態 ──
    public KanbanCard moveCard(String id, String newStatus) {
        if (!isValidStatus(newStatus)) {
            throw new IllegalArgumentException("Invalid status: " + newStatus
                + ". Must be one of: " + COL_TODO + ", " + COL_IN_PROGRESS + ", " + COL_DONE);
        }
        KanbanCard card = cards.get(id);
        if (card == null) {
            throw new IllegalArgumentException("Card not found: " + id);
        }
        card.setStatus(newStatus);
        log.info("Kanban card moved: {} -> {}", id, newStatus);
        messagingTemplate.convertAndSend(TOPIC_KANBAN, getBoard());
        return card;
    }

    // ── 取得整個看板（依欄分組）──
    public Map<String, List<KanbanCard>> getBoard() {
        Map<String, List<KanbanCard>> board = cards.values().stream()
            .collect(Collectors.groupingBy(KanbanCard::getStatus));

        // 確保三欄都存在，即使是空的
        board.computeIfAbsent(COL_TODO,        k -> new ArrayList<>());
        board.computeIfAbsent(COL_IN_PROGRESS, k -> new ArrayList<>());
        board.computeIfAbsent(COL_DONE,        k -> new ArrayList<>());

        return board;
    }

    // ── 刪除卡片 ──
    public boolean deleteCard(String id) {
        KanbanCard removed = cards.remove(id);
        if (removed != null) {
            log.info("Kanban card deleted: {}", id);
            messagingTemplate.convertAndSend(TOPIC_KANBAN, getBoard());
            return true;
        }
        return false;
    }

    // ── 取得單一卡片 ──
    public KanbanCard getCard(String id) {
        return cards.get(id);
    }

    private boolean isValidStatus(String status) {
        return COL_TODO.equals(status)
            || COL_IN_PROGRESS.equals(status)
            || COL_DONE.equals(status);
    }

    // ── 內嵌卡片類別 ──
    @Data
    @Builder
    public static class KanbanCard {
        private String id;
        private String title;
        private String priority;   // High / Medium / Low
        private String status;     // To Do / In Progress / Done
        private long   createdAt;  // Unix ms
    }
}
