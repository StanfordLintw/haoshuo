# 我用 Claude 幫自己打造了一套 AI 通訊平台——好說（HaoShuo）開發全紀錄

> 好事實驗室 HDLAB · Stanford
> 標籤：#ClaudeCode #AI工具 #一人公司 #Proxmox #多Agent

---

## 為什麼要做這個？

我是一個人在跑公司的開發者，同時要寫程式、管專案、回訊息、部署服務。

有一天我在用 Arinova 的截圖時，突然想：

> 「這個東西——聊天 + AI Agent + 看板 + Skills 市集——其實就是我每天需要的工作環境。為什麼不自己做一個？」

更重要的是：我發現**Discord Bot + Notion + Linear + Slack 四個工具可以合成一個**，
而且這個合體版可以讓 AI Agent 直接在裡面幫我開票、派工、寫筆記。

於是好說（HaoShuo）就誕生了。

---

## 架構是什麼？

整個系統分三層：

```
前端（React）
    ↕ REST API + WebSocket
後端（Spring Boot）
    ↕ Claude API
AI Agent 層（tmux + claude CLI × 5）
```

### Agent 團隊：好事能力有限公司

我在 Proxmox 的 CT 上，用 tmux 同時跑 5 個 Claude CLI session，
每個都有自己的角色和 SOUL.md：

| Agent | 角色 | 負責 |
|-------|------|------|
| 小史 | PM | 拆解任務、開卡、派工 |
| 大史 | CTO | 後端架構、API 設計 |
| 小紅 | Frontend | UI、React 元件 |
| 小林 | Tester | 驗證、Bug 回報 |
| 小蘭 | DevOps | 部署、筆記、memory |

### 為什麼用 tmux 而不是 API？

因為我用的是 **Claude MAX 訂閱**，不是 API 計費。
`tmux + claude --dangerously-skip-permissions` 讓我能直接跑 CLI，
不需要擔心 token 費用，Agent 可以做得更深入。

---

## 最難的部分：防斷線設計

這是我踩過最多坑的地方。

每次 Claude Code session 重開，context 就清空了，
Agent 完全不知道上次做到哪，要重新解釋一遍超花時間。

我的解法是**雙軌 Memory 系統**：

```
每次任務結束，小蘭負責：

1. 寫詳細筆記 → ./notes/YYYY-MM-DD_任務名.md
   （包含遇到的問題、嘗試方法、最終解法）

2. 更新精華 Memory → ./memory/current.md
   （最新紀錄在最上面，新 session 開始先讀這個）
```

新 session 開始時，只要說「讀 CLAUDE.md，確認現在狀態」，
小史就會讀 memory 最新幾行，30 秒內接回上次進度。

---

## Skill Mentor：共用技能庫

我在 Proxmox CT104（192.168.0.245）上跑了一個 **MCP SSE 服務**，
叫做 Skill Mentor，存放所有 Agent 共用的 SKILL.md 文件。

```json
// .claude/mcp.json
{
  "mcpServers": {
    "skill-mentor": {
      "type": "sse",
      "url": "http://192.168.0.245/sse"
    }
  }
}
```

每次任務開始，Agent 都會先去 Skill Mentor 查有沒有相關資源，
然後才開始寫程式。這讓我的 Agent 不會重複發明輪子。

---

## CLAUDE.md 是靈魂

整個系統的核心是一份 `CLAUDE.md`，放在專案根目錄。

它定義了：
- 執行模式（`--dangerously-skip-permissions`）
- Agent 團隊的調度規則
- 任務執行的標準流程
- 筆記和 memory 的格式規範

有了這份文件，我只需要說一句話，
五個 Agent 就知道怎麼分工、怎麼記錄、怎麼交接。

---

## 好說的核心功能

**聊天 × Agent 派工**
- 跟 Linda（PM Agent）說「開卡，修復 wiki 權限」
- Linda 自動開卡、回傳卡片 ID、加進看板

**看板整合**
- 對話視窗右側直接顯示 Kanban
- 卡片 ID 出現在對話泡泡裡，點擊可以查看詳情
- 說「開工」→ Agent 立刻派工並更新狀態

**Skills 市集**
- 自己寫的 Skill 可以 publish 給群組裡其他人安裝
- 支援 private / 群組 / 公開 三種範圍

---

## CT109 的規格設計

整套服務跑在 Proxmox 的 CT109 上：

```
CPU：4 vCPU
RAM：8 GB（上限 10 GB）
Disk：20 GB
OS：Ubuntu 22.04 LTS
nesting=1（tmux 需要）
```

RAM 計算邏輯：
```
5 個 claude CLI × 500 MB  = 2,500 MB
Spring Boot backend        =   500 MB
Nginx + 系統               =   350 MB
緩衝                       = 4,650 MB
─────────────────────────────────────
合計分配                     8,000 MB  ✅
```

---

## 幾個讓我最有感的設計

**1. 一次只做一個任務**
每次對話只處理一個步驟，強迫自己不要跳太快，Agent 的輸出品質明顯提高。

**2. 小蘭的存在**
我發現很多 Agent 系統的問題是「做完沒人收尾」，任務散落各地沒有記錄。
加入小蘭（DevOps/文件）之後，每次任務都有完整的筆記和 memory，
斷線重啟不再是問題。

**3. tmux 工作區可視化**
```
Window 1：小史 PM    | Window 4：小林 Test
Window 2：大史 CTO   | Window 5：小蘭 DevOps
Window 3：小紅 FE    | Window 6：Services
```
一個螢幕看到所有 Agent 的狀態，比多個終端視窗清晰多了。

---

## 目前進度與下一步

✅ 完成：
- 前端 Demo（HTML 版，功能完整）
- React 正式版框架
- Spring Boot 後端 + Claude API 串接
- CT109 環境規格與初始化腳本
- 5 個 Agent SOUL.md 定義
- CLAUDE.md 完整規範

🔄 進行中：
- WebSocket 即時訊息（Agent 回應直接推送）
- 好說專屬 Skill 市集

📋 計劃：
- 10+ Agent 擴充（CT109 RAM 上限調至 16 GB）
- claude-channel-daemon 整合（從 LINE/Discord 遠端控制 Agent）
- LINE Bot 整合（手機也能跟 Agent 對話）

---

## 給想做類似事情的人

幾個我覺得最重要的原則：

1. **先寫 CLAUDE.md，再寫程式**
   讓 AI 知道規則比讓 AI 寫程式更重要。

2. **筆記是資產，不是負擔**
   每次任務的 notes 和 memory 是你下次能快速接上的唯一方式。

3. **用訂閱方案跑 CLI，而不是 API 計費**
   `claude --dangerously-skip-permissions` 讓 Agent 做事更大膽，
   MAX 訂閱不用擔心每次呼叫的費用。

4. **每個 Agent 要有個性**
   SOUL.md 定義個性之後，Agent 的回應品質和一致性明顯提升。

---

如果你也在做類似的東西，歡迎在留言分享！
或者直接來 HDLAB Discord 找我聊 👋

---

*好事實驗室 HDLAB · Stanford · 2025*
*#ClaudeCode #AI通訊 #多Agent #Proxmox #tmux #好說HaoShuo*
