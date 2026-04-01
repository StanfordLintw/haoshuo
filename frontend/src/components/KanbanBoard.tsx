import React, { useState } from 'react'
import { useKanban, KanbanCard, KanbanStatus, KanbanPriority } from '../hooks/useKanban'

const PRIORITY_COLORS: Record<KanbanPriority, string> = {
  High: 'var(--accent-red)',
  Medium: 'var(--accent-yellow)',
  Low: 'var(--accent-green)',
}

const NEXT_STATUS: Record<KanbanStatus, KanbanStatus> = {
  'To Do': 'In Progress',
  'In Progress': 'Done',
  'Done': 'To Do',
}

const COLUMN_ICONS: Record<KanbanStatus, string> = {
  'To Do': '📋',
  'In Progress': '⚙️',
  'Done': '✅',
}

interface CardProps {
  card: KanbanCard
  onMove: (id: string, status: KanbanStatus) => void
}

function Card({ card, onMove }: CardProps) {
  const [showMenu, setShowMenu] = useState(false)
  const next = NEXT_STATUS[card.status]

  return (
    <div className="kanban-card" onClick={() => setShowMenu(v => !v)}>
      <div className="kanban-card-header">
        <span
          className="kanban-priority-badge"
          style={{ background: PRIORITY_COLORS[card.priority] }}
        >
          {card.priority}
        </span>
      </div>
      <div className="kanban-card-title">{card.title}</div>
      <div className="kanban-card-footer">
        <span className="kanban-card-date">
          {new Date(card.createdAt).toLocaleDateString('zh-TW')}
        </span>
      </div>

      {showMenu && (
        <div className="kanban-card-menu" onClick={e => e.stopPropagation()}>
          <button
            className="kanban-move-btn"
            onClick={() => {
              onMove(card.id, next)
              setShowMenu(false)
            }}
          >
            移至「{next}」{COLUMN_ICONS[next]}
          </button>
          <button
            className="kanban-menu-close"
            onClick={() => setShowMenu(false)}
          >
            取消
          </button>
        </div>
      )}
    </div>
  )
}

export default function KanbanBoard() {
  const { cards, columns, isLoading, error, addCard, moveCard } = useKanban()
  const [showAddForm, setShowAddForm] = useState(false)
  const [newTitle, setNewTitle] = useState('')
  const [newPriority, setNewPriority] = useState<KanbanPriority>('Medium')

  const handleAdd = () => {
    if (!newTitle.trim()) return
    addCard(newTitle.trim(), newPriority)
    setNewTitle('')
    setNewPriority('Medium')
    setShowAddForm(false)
  }

  return (
    <div className="kanban-board">
      <div className="kanban-header">
        <span className="kanban-title">看板</span>
        <button
          className="kanban-add-btn"
          onClick={() => setShowAddForm(v => !v)}
          title="新增卡片"
        >
          ＋
        </button>
      </div>

      {showAddForm && (
        <div className="kanban-add-form">
          <input
            className="kanban-add-input"
            placeholder="任務名稱..."
            value={newTitle}
            onChange={e => setNewTitle(e.target.value)}
            onKeyDown={e => e.key === 'Enter' && handleAdd()}
            autoFocus
          />
          <select
            className="kanban-add-select"
            value={newPriority}
            onChange={e => setNewPriority(e.target.value as KanbanPriority)}
          >
            <option value="High">High</option>
            <option value="Medium">Medium</option>
            <option value="Low">Low</option>
          </select>
          <div className="kanban-add-actions">
            <button className="kanban-add-confirm" onClick={handleAdd}>新增</button>
            <button className="kanban-add-cancel" onClick={() => setShowAddForm(false)}>取消</button>
          </div>
        </div>
      )}

      {isLoading && <div className="kanban-loading">載入中...</div>}
      {error && <div className="kanban-error">⚠️ {error}（顯示示範資料）</div>}

      <div className="kanban-columns">
        {columns.map(col => {
          const colCards = cards.filter(c => c.status === col)
          return (
            <div key={col} className="kanban-column">
              <div className="kanban-column-header">
                <span className="kanban-column-icon">{COLUMN_ICONS[col]}</span>
                <span className="kanban-column-name">{col}</span>
                <span className="kanban-column-count">{colCards.length}</span>
              </div>
              <div className="kanban-column-cards">
                {colCards.map(card => (
                  <Card key={card.id} card={card} onMove={moveCard} />
                ))}
                {colCards.length === 0 && (
                  <div className="kanban-empty-col">無任務</div>
                )}
              </div>
            </div>
          )
        })}
      </div>
    </div>
  )
}
