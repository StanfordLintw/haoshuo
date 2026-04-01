package com.hdlab.haoshuo.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 單一對話的訊息歷史。
 * 使用 CopyOnWriteArrayList 保證多執行緒讀取安全；
 * 寫入（addUserMessage / addAssistantMessage / appendToLastAssistantMessage）
 * 透過 synchronized 方法序列化，確保串流 delta 不競爭。
 */
public class ConversationHistory {

    private final String agentId;

    /**
     * 每個元素結構：{"role": "user"|"assistant", "content": "..."}
     * CopyOnWriteArrayList 讓讀取端（getMessages）不需要鎖。
     */
    private final CopyOnWriteArrayList<Map<String, String>> messages = new CopyOnWriteArrayList<>();

    public ConversationHistory(String agentId) {
        this.agentId = agentId;
    }

    public String getAgentId() {
        return agentId;
    }

    /** 加入使用者訊息 */
    public synchronized void addUserMessage(String content) {
        messages.add(Map.of("role", "user", "content", content));
    }

    /** 加入 Assistant 完整訊息（非串流用） */
    public synchronized void addAssistantMessage(String content) {
        messages.add(Map.of("role", "assistant", "content", content));
    }

    /**
     * 串流時先插入一個空的 assistant 訊息佔位，
     * 再由 appendToLastAssistantMessage 逐步累積 delta。
     * 若最後一則已是 assistant 就直接 append，否則新增。
     */
    public synchronized void appendToLastAssistantMessage(String delta) {
        if (delta == null || delta.isEmpty()) return;

        if (!messages.isEmpty()) {
            Map<String, String> last = messages.get(messages.size() - 1);
            if ("assistant".equals(last.get("role"))) {
                String updated = last.get("content") + delta;
                messages.set(messages.size() - 1, Map.of("role", "assistant", "content", updated));
                return;
            }
        }
        // 沒有佔位時新建
        messages.add(Map.of("role", "assistant", "content", delta));
    }

    /**
     * 回傳不可變快照（供 Claude API 送出）。
     */
    public List<Map<String, String>> getMessages() {
        return new ArrayList<>(messages);
    }

    public int size() {
        return messages.size();
    }
}
