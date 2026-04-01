# 好說 HaoShuo
> 好事實驗室 HDLAB — AI-native 通訊平台

## 架構
- **前端**：React 18 + TypeScript + Vite
- **後端**：Spring Boot 3.2 + Java 21
- **AI**：Claude API（claude-opus-4-6）+ tmux subagent × 5
- **部署**：Proxmox CT109 + Nginx + Cloudflare Tunnel

## 快速開始

### 後端
```bash
cd backend
cp ../.env.example ../.env  # 填入 API key
./mvnw spring-boot:run
```

### 前端
```bash
cd frontend
npm install
npm run dev
# → http://localhost:3000
```

### Agent 團隊（CT109）
```bash
hs-start   # tmuxinator start haoshuo
hs-status  # 查看狀態
```

## Agent 團隊
| Agent | 角色 | Window |
|-------|------|--------|
| 小史 | PM | tmux w1 |
| 大史 | CTO | tmux w2 |
| 小紅 | Frontend | tmux w3 |
| 小林 | Tester | tmux w4 |
| 小蘭 | DevOps | tmux w5 |

## 目錄結構
```
haoshuo/
├── CLAUDE.md        ← AI 規範（必讀）
├── backend/         ← Spring Boot
├── frontend/        ← React
├── agents/          ← 5 個 SOUL.md
├── memory/          ← 累積 Memory
├── notes/           ← 任務筆記
└── scripts/         ← 管理腳本
```
