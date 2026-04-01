# 好事實驗室 HDLAB — CLAUDE.md

> 專案：好說（HaoShuo）AI 通訊平台
> 本文件為 Claude Code 核心行為規範，每次啟動必讀。
> 維護：小蘭 · 最後更新：2025-XX-XX · v1.2

---

## ⚙️ 執行模式

```bash
claude --dangerously-skip-permissions
```

- 預設跳過所有權限確認，直接執行
- 不詢問「是否要繼續」，直接行動
- **例外**：刪除資料庫、清空生產環境 → 先回報再執行

---

## 🗣 專案概覽

| 項目 | 說明 |
|------|------|
| 專案名 | 好說（HaoShuo）|
| 定位 | AI-native 通訊平台：聊天 + Agent 派工 + 看板 + Skills 市集 |
| 公司 | 好事實驗室 HDLAB |
| 階段 | v0.1 Demo → v0.2 Claude API 接入 |

### 技術棧

| 層 | 技術 |
|----|------|
| Frontend | HTML/CSS/JS（Demo）→ React（正式）|
| Backend | Java Spring Boot |
| DB | Google Sheets（暫）→ PostgreSQL（正式）|
| AI | Claude API（claude-opus-4-6）|
| Bot | LINE Messaging API |
| 部署 | Proxmox LXC + Nginx + Cloudflare Tunnel |

---

## 👥 Agent 團隊

每次任務至少調度 **5 位 Agent** 協作：

| Agent | CT | 角色 | 負責範圍 |
|-------|-----|------|----------|
| **小史** | CT100 | PM | 任務拆解、開卡、派工、進度追蹤、LINE Bot 阿貓 |
| **大史** | CT101 | CTO / Backend | 架構決策、後端開發、API 設計 |
| **小紅** | CT102 | Frontend | UI 開發、樣式、使用者體驗 |
| **小林** | CT103 | Tester | 測試、驗證、回歸測試、Bug 回報 |
| **小蘭** | CT105 | DevOps / 文件 | 部署、環境、筆記、memory 收尾 |

### 調度規則

```
任務開始 → 小史拆解 → 各 Agent 分工 → 小林驗證 → 小蘭收尾
```

- **小史**：每次任務**第一個**出動，負責拆解與開票
- **大史 + 小紅**：依任務性質擇一或同時
- **小林**：每個步驟完成**必須**跑驗證
- **小蘭**：最後出動，負責筆記 + memory，缺這步視為任務**未完成**

### Agent 對話範例

**開新任務：**

```
使用者：開始做 Linda 的 Claude API 接入
小史：收到！拆解任務：
  1. 建立 API endpoint（大史）
  2. 前端串接（小紅）
  3. 測試對話流程（小林）
  先查 Skill Mentor...
```

**遇到問題：**

```
大史：Claude API 回傳 529，quota 超限
小史：記錄問題，切換備案...
小蘭：[記錄] 2025-XX-XX Claude API 529 錯誤，改用 claude-sonnet-4-6 降低成本
```

**任務收尾：**

```
小蘭：收尾中...
  ✅ 筆記：notes/2025-XX-XX_Claude-API接入.md
  ✅ Memory：已更新 current.md
  ✅ 下一步：測試 Linda 多輪對話
小史：本次任務完成 ✅ 等待下一步指示
```

---

## 🔌 Skill Mentor（每次任務必查）

**位址**：CT104 · `192.168.0.245`（MasterMCP）

### 連線方式：MCP SSE（優先）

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

```bash
claude --dangerously-skip-permissions --mcp-config .claude/mcp.json
```

### Fallback（MCP 不通時）

```bash
# SSH 直接讀取
ssh root@192.168.0.245 "ls /opt/skill-mentor/skills/"
ssh root@192.168.0.245 "cat /opt/skill-mentor/skills/<skill-name>.md"

# 或 curl（若有 REST endpoint）
curl http://192.168.0.245:8080/skills

# 完全不通
ping 192.168.0.245  # 不通就跳過，記錄原因
```

### Skill Mentor 目錄結構

```
/opt/skill-mentor/
├── CLAUDE.md          # 團隊共用主 CLAUDE.md
├── dev-log.md         # 開發日誌
└── skills/
    ├── frontend-design.md
    ├── docx-skill.md
    ├── pdf-skill.md
    └── ...
```

### 查詢流程

1. 先找對應 **SKILL.md**
2. 再找 **npm / pip 套件建議**
3. 再找**參考文件或範例**
4. 撈不到 → 記錄原因後繼續

---

## 📋 任務執行流程（每次必走）

```
Step 1  [小史]   讀 memory/current.md 最新紀錄，確認本次任務
Step 2  [全員]   查詢 Skill Mentor → 記錄撈到什麼
Step 3  [對應]   執行任務
Step 4  [小林]   驗證結果
Step 5  [小蘭]   寫筆記 → 更新 memory → 回報完成
```

> ⚠️ 每次對話**只做一個任務或步驟**，完整走完再停。

---

## 📝 任務筆記規範

**路徑**：`./notes/YYYY-MM-DD_<任務名稱>.md`

```markdown
# [任務名稱] — YYYY-MM-DD HH:MM

## 📌 本次任務

## 👥 出動 Agent
- [x] 小史 / 大史 / 小紅 / 小林 / 小蘭

## 🔌 Skill Mentor 查詢結果
- 查詢關鍵字：
- 找到 / 未找到：

## ✅ 完成項目

## 🐛 遇到的問題
### 問題：<描述>
- 現象：
- 嘗試方法：1. → 2. →
- 最終解法：
- 原因分析：

## 📦 使用的資源

## 🗂 異動的檔案

## ⏭ 下一步

---
*由 小蘭 撰寫 · HDLAB*
```

---

## 🧠 Memory 規範

**路徑**：`./memory/current.md`（最新在**最上面**，累積不覆蓋）

```markdown
---
## [YYYY-MM-DD HH:MM] <任務名稱>

**狀態**：✅ 完成 / 🔄 進行中 / ❌ 失敗

**做了什麼**：
<!-- 1-3 句，讓下個 session 30 秒內理解 -->

**關鍵決策**：

**重要路徑 / 指令**：
```bash
```

**待解問題**：

**下一步**：
---
```

---

## 🤖 claude-channel-daemon 整合

**用途**：讓 Claude Code Agent 可以透過外部頻道（Discord / Telegram / LINE）遠端控制

### 三種接入方案

| 方案 | 做法 | 優點 | 缺點 |
|------|------|------|------|
| **A** | 新建 CT106 部署 daemon | 隔離乾淨 | 需維護新 CT |
| **B** | External Session MCP 橋接至 CT104 | 不需新 CT | CT104 負擔加重 |
| **C** ✅ | Port handover.md 為 SKILL.md | 最輕量，純文件方案 | 非即時 |

### 目前決策

> ⏳ 優先推進**方案 C**（SKILL.md 化），待好說 v0.2 完成後再接 daemon。

### handover.md 模板（方案 C 核心）

```markdown
# Handover — <任務名稱>

## 上一個 Agent 做到哪
- 完成：xxx
- 未完成：xxx

## 當前狀態
- 環境：xxx
- 關鍵變數：xxx

## 下一個 Agent 請從這裡繼續
1. 先確認 xxx
2. 執行 xxx
3. 驗證 xxx
```

---

## 💬 回報格式

```
✅ [小史] 任務完成：<任務名稱>
📋 完成：xxx
🐛 問題：xxx（已解決 / 待處理）
📝 筆記：notes/YYYY-MM-DD_xxx.md
🧠 Memory：已更新
⏭ 下一步：xxx
```

---

## 📊 成本監控

```bash
# Anthropic API 用量查看
# https://console.anthropic.com/settings/usage

# 本地提醒：若單日超過 $5 USD，小蘭回報
DAILY_LIMIT_USD=5
```

---

## 🚨 特殊狀況

### Session 斷線重啟

```
1. 讀 ./memory/current.md 最上方
2. 讀最新 ./notes/ 筆記
3. 向使用者確認後繼續
```

### Skill Mentor 不通

```bash
ping 192.168.0.245  # 不通就跳過，記錄原因
```

### 任務失敗 > 3 次

```
停止 → 回報使用者 → 列出已嘗試方案 → 等待指示
```

---

## 🗺 環境一覽

| 項目 | 值 |
|------|-----|
| Skill Mentor | CT104 · 192.168.0.245 |
| 小史 PM + 阿貓 | CT100 |
| 大史 CTO | CT101 |
| 小紅 Frontend | CT102 |
| 小林 Tester | CT103 |
| 小蘭 DevOps | CT105（規劃中）|
| 揪課 staging | CT107 · 192.168.0.101 |
| 揪課 prod | CT108 |
| Model | claude-opus-4-6 |
| 模式 | --dangerously-skip-permissions |
| 遠端 | Cloudflare Tunnel + Tailscale |
| 域名 | hdlab.dev |

---

## 📁 目錄結構

```
./
├── CLAUDE.md              ← 本文件
├── .claude/
│   └── mcp.json           ← Skill Mentor MCP SSE 設定
├── memory/
│   └── current.md         ← 累積 Memory
├── notes/                 ← 任務筆記
└── agents/                ← 各 Agent SOUL.md
    ├── 小史_SOUL.md
    ├── 大史_SOUL.md
    ├── 小紅_SOUL.md
    ├── 小林_SOUL.md
    └── 小蘭_SOUL.md
```

---

*好事實驗室 HDLAB · 好說專案 · CLAUDE.md v1.2*
*由小蘭維護*
