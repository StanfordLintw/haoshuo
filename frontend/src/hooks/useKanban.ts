import { useState, useCallback, useEffect } from 'react'
import { useWebSocket } from './useWebSocket'

export type KanbanStatus = 'To Do' | 'In Progress' | 'Done'
export type KanbanPriority = 'High' | 'Medium' | 'Low'

export interface KanbanCard {
  id: string
  title: string
  priority: KanbanPriority
  status: KanbanStatus
  createdAt: string
}

const COLUMNS: KanbanStatus[] = ['To Do', 'In Progress', 'Done']

export function useKanban() {
  const [cards, setCards] = useState<KanbanCard[]>([])
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const fetchBoard = useCallback(async () => {
    setIsLoading(true)
    setError(null)
    try {
      const res = await fetch('/api/kanban')
      if (!res.ok) throw new Error(`HTTP error: ${res.status}`)
      const data: KanbanCard[] = await res.json()
      setCards(data)
    } catch (err) {
      setError('無法載入看板資料')
      // 載入失敗時使用預設示範資料
      setCards([
        { id: 'demo-1', title: 'Claude API 接入', priority: 'High', status: 'In Progress', createdAt: new Date().toISOString() },
        { id: 'demo-2', title: 'LINE Bot 設定', priority: 'Medium', status: 'To Do', createdAt: new Date().toISOString() },
        { id: 'demo-3', title: 'UI 設計定稿', priority: 'Low', status: 'Done', createdAt: new Date().toISOString() },
        { id: 'demo-4', title: '後端 API 設計', priority: 'High', status: 'To Do', createdAt: new Date().toISOString() },
        { id: 'demo-5', title: '資料庫 Schema', priority: 'Medium', status: 'In Progress', createdAt: new Date().toISOString() },
      ])
    } finally {
      setIsLoading(false)
    }
  }, [])

  const addCard = useCallback(async (title: string, priority: KanbanPriority) => {
    try {
      const res = await fetch('/api/kanban/cards', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ title, priority }),
      })
      if (!res.ok) throw new Error(`HTTP error: ${res.status}`)
      const newCard: KanbanCard = await res.json()
      setCards(prev => [...prev, newCard])
    } catch {
      // Optimistic local add when backend unavailable
      const localCard: KanbanCard = {
        id: `local-${Date.now()}`,
        title,
        priority,
        status: 'To Do',
        createdAt: new Date().toISOString(),
      }
      setCards(prev => [...prev, localCard])
    }
  }, [])

  const moveCard = useCallback(async (id: string, status: KanbanStatus) => {
    // Optimistic update
    setCards(prev => prev.map(c => c.id === id ? { ...c, status } : c))

    try {
      const res = await fetch(`/api/kanban/cards/${id}/move`, {
        method: 'PUT',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status }),
      })
      if (!res.ok) throw new Error(`HTTP error: ${res.status}`)
    } catch {
      // Optimistic update stays — backend will sync later
    }
  }, [])

  // 初始載入
  useEffect(() => {
    fetchBoard()
  }, [fetchBoard])

  // WebSocket 即時更新：收到後端推送的完整看板時取代現有 cards
  useWebSocket('/topic/kanban', (data) => {
    // 後端可推送整批 KanbanCard[]，或單張卡片的 patch event
    if (Array.isArray(data)) {
      setCards(data as KanbanCard[])
    } else if (data && typeof data === 'object') {
      const event = data as { type?: string; card?: KanbanCard }
      if (event.type === 'update' && event.card) {
        setCards(prev =>
          prev.map(c => c.id === event.card!.id ? event.card! : c)
        )
      } else if (event.type === 'add' && event.card) {
        setCards(prev => {
          const exists = prev.some(c => c.id === event.card!.id)
          return exists ? prev : [...prev, event.card!]
        })
      } else if (event.type === 'delete' && event.card) {
        setCards(prev => prev.filter(c => c.id !== event.card!.id))
      }
    }
  })

  return { cards, columns: COLUMNS, isLoading, error, fetchBoard, addCard, moveCard }
}
