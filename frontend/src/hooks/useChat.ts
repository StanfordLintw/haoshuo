// src/hooks/useChat.ts
import { useState, useCallback, useRef } from 'react'
import { sendMessage, streamMessage, ChatResponse } from '../api/claude'
import { v4 as uuidv4 } from 'uuid'

export interface Message {
  id: string
  role: 'user' | 'assistant'
  content: string
  agentId: string
  timestamp: number
  isStreaming?: boolean
  ticketRef?: {
    cardId: string
    title: string
    priority: string
  }
}

export function useChat(agentId: string) {
  const [messages, setMessages] = useState<Message[]>([])
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState<string | null>(null)
  const conversationId = useRef(uuidv4())

  const send = useCallback(async (text: string) => {
    if (!text.trim() || isLoading) return

    const userMsg: Message = {
      id: uuidv4(),
      role: 'user',
      content: text,
      agentId: 'user',
      timestamp: Date.now(),
    }

    setMessages(prev => [...prev, userMsg])
    setIsLoading(true)
    setError(null)

    // 預先加入空的 assistant 訊息（串流用）
    const assistantMsgId = uuidv4()
    const assistantMsg: Message = {
      id: assistantMsgId,
      role: 'assistant',
      content: '',
      agentId,
      timestamp: Date.now(),
      isStreaming: true,
    }
    setMessages(prev => [...prev, assistantMsg])

    try {
      let fullContent = ''

      // 使用串流 API
      for await (const delta of streamMessage({
        agentId,
        message: text,
        conversationId: conversationId.current,
      })) {
        fullContent += delta
        setMessages(prev =>
          prev.map(m =>
            m.id === assistantMsgId
              ? { ...m, content: fullContent }
              : m
          )
        )
      }

      // 串流結束，標記完成
      setMessages(prev =>
        prev.map(m =>
          m.id === assistantMsgId
            ? { ...m, isStreaming: false }
            : m
        )
      )
    } catch (err) {
      // 串流失敗，fallback 到一般 API
      try {
        const res: ChatResponse = await sendMessage({
          agentId,
          message: text,
          conversationId: conversationId.current,
        })
        setMessages(prev =>
          prev.map(m =>
            m.id === assistantMsgId
              ? {
                  ...m,
                  content: res.content,
                  isStreaming: false,
                  ticketRef: res.ticketRef,
                }
              : m
          )
        )
      } catch (_fallbackErr) {
        setError('無法連接到 AI 服務，請確認後端是否啟動')
        setMessages(prev => prev.filter(m => m.id !== assistantMsgId))
      }
    } finally {
      setIsLoading(false)
    }
  }, [agentId, isLoading])

  const clearHistory = useCallback(() => {
    setMessages([])
    conversationId.current = uuidv4()
  }, [])

  return { messages, isLoading, error, send, clearHistory, conversationId: conversationId.current }
}
