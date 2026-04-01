package com.hdlab.haoshuo.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChatMessage {

    /** Agent 識別碼，如 "linda"、"大史" */
    private String agentId;

    /** 訊息內文 */
    private String content;

    /** 對話 ID（用於維持多輪歷史） */
    private String conversationId;

    /** 訊息時間戳（Unix ms） */
    private long timestamp;

    /** 是否觸發開卡 */
    @Builder.Default
    private boolean isTicket = false;

    /** 開卡資訊（僅 isTicket=true 時存在） */
    private TicketRef ticketRef;

    // ── 巢狀卡片參考類 ──
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class TicketRef {
        private String cardId;
        private String title;
        private String priority;
    }
}
