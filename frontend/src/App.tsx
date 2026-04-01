import React, { useState } from 'react'
import Sidebar, { Contact } from './components/Sidebar'
import ChatView from './components/ChatView'
import KanbanBoard from './components/KanbanBoard'
import SkillsPage from './pages/SkillsPage'

type Page = 'chat' | 'skills'

const DEFAULT_CONTACTS: Contact[] = [
  {
    id: 'linda',
    name: 'Linda PM',
    isAgent: true,
    isOnline: true,
    lastMessage: '任務已拆解完成，請確認...',
    timestamp: '剛剛',
    unread: 2,
  },
  {
    id: 'lucy',
    name: 'Lucy Task',
    isAgent: true,
    isOnline: true,
    lastMessage: '已建立 3 張看板卡片',
    timestamp: '5 分',
  },
  {
    id: 'rose',
    name: 'Rose Note',
    isAgent: true,
    isOnline: false,
    lastMessage: '筆記已更新',
    timestamp: '1 時',
  },
  {
    id: 'dashi',
    name: '大史 CTO',
    isAgent: true,
    isOnline: true,
    lastMessage: 'API endpoint 設計中...',
    timestamp: '2 時',
  },
  {
    id: 'xiaoshi',
    name: '小史 PM',
    isAgent: true,
    isOnline: true,
    lastMessage: '本次任務完成 ✅',
    timestamp: '3 時',
  },
]

const NAV_ITEMS: { page: Page; icon: string; label: string }[] = [
  { page: 'chat', icon: '💬', label: '聊天' },
  { page: 'skills', icon: '🎮', label: 'Skills' },
]

export default function App() {
  const [activePage, setActivePage] = useState<Page>('chat')
  const [activeId, setActiveId] = useState<string>(DEFAULT_CONTACTS[0].id)

  const activeContact = DEFAULT_CONTACTS.find(c => c.id === activeId) ?? DEFAULT_CONTACTS[0]

  return (
    <div className="app-layout">
      {/* 最左側 icon 導航列 */}
      <nav className="app-nav">
        {NAV_ITEMS.map(item => (
          <button
            key={item.page}
            className={`nav-icon${activePage === item.page ? ' nav-icon--active' : ''}`}
            title={item.label}
            onClick={() => setActivePage(item.page)}
          >
            {item.icon}
          </button>
        ))}
      </nav>

      {activePage === 'chat' ? (
        <>
          <Sidebar
            contacts={DEFAULT_CONTACTS}
            activeId={activeId}
            onSelect={setActiveId}
          />
          <main className="app-main">
            <ChatView
              agentId={activeContact.id}
              agentName={activeContact.name}
            />
          </main>
          <aside className="app-right">
            <KanbanBoard />
          </aside>
        </>
      ) : (
        <div className="app-fullpage">
          <SkillsPage />
        </div>
      )}
    </div>
  )
}
