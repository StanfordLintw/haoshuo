package com.hdlab.haoshuo.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.*;

/**
 * ConversationHistory 行為測試。
 * 不需要 Spring context，直接 new。
 */
class ConversationHistoryTest {

    private ConversationHistory history;

    @BeforeEach
    void setUp() {
        history = new ConversationHistory("linda");
    }

    // ── addUserMessage ──────────────────────────────────────────────────

    @Test
    @DisplayName("addUserMessage：加入後訊息列表長度增加 1，role 應為 user")
    void addUserMessage_shouldAppendMessageWithRoleUser() {
        history.addUserMessage("你好");

        List<Map<String, String>> messages = history.getMessages();

        assertThat(messages).hasSize(1);
        assertThat(messages.get(0)).containsEntry("role", "user")
                                   .containsEntry("content", "你好");
    }

    @Test
    @DisplayName("addUserMessage：連續加入多則，順序應與插入順序一致")
    void addUserMessage_multipleMessages_shouldPreserveOrder() {
        history.addUserMessage("第一則");
        history.addUserMessage("第二則");
        history.addUserMessage("第三則");

        List<Map<String, String>> messages = history.getMessages();

        assertThat(messages).hasSize(3);
        assertThat(messages.get(0).get("content")).isEqualTo("第一則");
        assertThat(messages.get(1).get("content")).isEqualTo("第二則");
        assertThat(messages.get(2).get("content")).isEqualTo("第三則");
    }

    // ── addAssistantMessage ──────────────────────────────────────────────────

    @Test
    @DisplayName("addAssistantMessage：加入後 role 應為 assistant，content 正確")
    void addAssistantMessage_shouldAppendMessageWithRoleAssistant() {
        history.addAssistantMessage("我是 Linda");

        List<Map<String, String>> messages = history.getMessages();

        assertThat(messages).hasSize(1);
        assertThat(messages.get(0)).containsEntry("role", "assistant")
                                   .containsEntry("content", "我是 Linda");
    }

    // ── appendToLastAssistantMessage ──────────────────────────────────────────────────

    @Test
    @DisplayName("appendToLastAssistantMessage：最後一則是 assistant 時，content 應累積 delta")
    void appendToLastAssistantMessage_shouldAccumulateDelta() {
        history.addUserMessage("請說話");
        history.addAssistantMessage("Hello");

        history.appendToLastAssistantMessage(", World");
        history.appendToLastAssistantMessage("!");

        List<Map<String, String>> messages = history.getMessages();
        String lastContent = messages.get(messages.size() - 1).get("content");

        assertThat(lastContent).isEqualTo("Hello, World!");
    }

    @Test
    @DisplayName("appendToLastAssistantMessage：空訊息列表時，應自動建立新的 assistant 條目")
    void appendToLastAssistantMessage_whenNoMessages_shouldCreateNewEntry() {
        history.appendToLastAssistantMessage("第一個 delta");

        List<Map<String, String>> messages = history.getMessages();

        assertThat(messages).hasSize(1);
        assertThat(messages.get(0)).containsEntry("role", "assistant")
                                   .containsEntry("content", "第一個 delta");
    }

    @Test
    @DisplayName("appendToLastAssistantMessage：最後一則是 user 時，應新增 assistant 條目")
    void appendToLastAssistantMessage_whenLastIsUser_shouldCreateNewAssistantEntry() {
        history.addUserMessage("使用者說話");

        history.appendToLastAssistantMessage("Assistant 回應");

        List<Map<String, String>> messages = history.getMessages();

        assertThat(messages).hasSize(2);
        assertThat(messages.get(1)).containsEntry("role", "assistant")
                                   .containsEntry("content", "Assistant 回應");
    }

    @Test
    @DisplayName("appendToLastAssistantMessage：delta 為 null 或空字串時，不應改變訊息列表")
    void appendToLastAssistantMessage_withNullOrEmpty_shouldBeNoOp() {
        history.addAssistantMessage("原始內容");

        history.appendToLastAssistantMessage(null);
        history.appendToLastAssistantMessage("");

        List<Map<String, String>> messages = history.getMessages();

        assertThat(messages).hasSize(1);
        assertThat(messages.get(0).get("content")).isEqualTo("原始內容");
    }

    // ── getMessages snapshot ──────────────────────────────────────────────────

    @Test
    @DisplayName("getMessages：回傳快照；修改快照不應影響原本的訊息列表")
    void getMessages_shouldReturnSnapshot() {
        history.addUserMessage("原始訊息");

        List<Map<String, String>> snapshot = history.getMessages();
        // 修改快照
        snapshot.clear();

        // 原本的 history 不受影響
        assertThat(history.getMessages()).hasSize(1);
        assertThat(history.size()).isEqualTo(1);
    }

    // ── size ──────────────────────────────────────────────────

    @Test
    @DisplayName("size：應回傳訊息總數")
    void size_shouldReturnTotalMessageCount() {
        assertThat(history.size()).isEqualTo(0);

        history.addUserMessage("A");
        history.addAssistantMessage("B");

        assertThat(history.size()).isEqualTo(2);
    }

    // ── concurrentAccess ──────────────────────────────────────────────────

    @Test
    @DisplayName("concurrentAccess：100 個 thread 同時呼叫 addUserMessage，不應資料損毀")
    void concurrentAccess_shouldNotCorruptHistory() throws InterruptedException {
        int threadCount = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            final int idx = i;
            executor.submit(() -> {
                try {
                    history.addUserMessage("訊息 " + idx);
                } finally {
                    latch.countDown();
                }
            });
        }

        boolean finished = latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();

        assertThat(finished).isTrue();
        // 每個 thread 加入一則，總數應為 100
        assertThat(history.size()).isEqualTo(threadCount);
        // 所有訊息 role 都應為 user
        assertThat(history.getMessages())
            .allMatch(m -> "user".equals(m.get("role")));
    }

    // ── agentId ──────────────────────────────────────────────────

    @Test
    @DisplayName("getAgentId：應回傳建構時傳入的 agentId")
    void getAgentId_shouldReturnConstructorValue() {
        ConversationHistory h = new ConversationHistory("大史");
        assertThat(h.getAgentId()).isEqualTo("大史");
    }
}
