package com.hdlab.haoshuo.controller;

import com.hdlab.haoshuo.service.KanbanService;
import com.hdlab.haoshuo.service.KanbanService.KanbanCard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/kanban")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class KanbanController {

    private final KanbanService kanbanService;

    /**
     * 取得整個看板（依欄分組）
     * GET /api/kanban
     */
    @GetMapping
    public ResponseEntity<Map<String, List<KanbanCard>>> getBoard() {
        return ResponseEntity.ok(kanbanService.getBoard());
    }

    /**
     * 新增卡片
     * POST /api/kanban/cards
     * Body: { "title": "...", "priority": "High|Medium|Low", "status": "To Do" }
     */
    @PostMapping("/cards")
    public ResponseEntity<?> addCard(@RequestBody Map<String, String> body) {
        String title    = body.get("title");
        String priority = body.getOrDefault("priority", "Medium");
        String status   = body.getOrDefault("status", KanbanService.COL_TODO);

        if (title == null || title.isBlank()) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "title is required"));
        }

        // 若未指定 id 則自動產生
        String id = body.getOrDefault("id", UUID.randomUUID().toString().replace("-", "").substring(0, 8));

        KanbanCard card = kanbanService.addCard(id, title, priority, status);
        return ResponseEntity.ok(card);
    }

    /**
     * 移動卡片到新狀態
     * PUT /api/kanban/cards/{id}/move
     * Body: { "status": "In Progress" }
     */
    @PutMapping("/cards/{id}/move")
    public ResponseEntity<?> moveCard(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        String newStatus = body.get("status");
        if (newStatus == null || newStatus.isBlank()) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", "status is required"));
        }
        try {
            KanbanCard card = kanbanService.moveCard(id, newStatus);
            return ResponseEntity.ok(card);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * 刪除卡片
     * DELETE /api/kanban/cards/{id}
     */
    @DeleteMapping("/cards/{id}")
    public ResponseEntity<Map<String, Object>> deleteCard(@PathVariable String id) {
        boolean deleted = kanbanService.deleteCard(id);
        if (deleted) {
            return ResponseEntity.ok(Map.of("deleted", true, "id", id));
        }
        return ResponseEntity.status(404)
            .body(Map.of("deleted", false, "error", "Card not found: " + id));
    }

    /**
     * WebSocket：前端主動拉取看板（一次性快照）
     * STOMP SEND /app/kanban.fetch → broadcast to /topic/kanban
     */
    @MessageMapping("/kanban.fetch")
    @SendTo("/topic/kanban")
    public Map<String, List<KanbanCard>> fetchBoard() {
        return kanbanService.getBoard();
    }
}
