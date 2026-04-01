import React, { useState, useRef, useEffect, KeyboardEvent } from 'react'
import { useChat } from '../hooks/useChat'

interface ChatViewProps {
  agentId: string
  agentName: string
}

function TicketBadge({ ticketRef }: { ticketRef: { cardId: string; title: string; priority: string } }) {
  const priorityColor: Record<string, string> = {
    High: 'var(--accent-red)',
    Medium: 'var(--accent-yellow)',
    Low: 'var(--accent-green)',
  }
  return (
    <div className="ticket-badge">
      <span
        className="ticket-priority"
        style={{ background: priorityColor[ticketRef.priority] ?? 'var(--accent-yellow)' }}
      >
        {ticketRef.priority}
      </span>
      <span className="ticket-title">{ticketRef.title}</span>
    </div>
  )
}

function StreamingCursor() {
  return <span className="streaming-cursor" />
}

export default function ChatView({ agentId, agentName }: ChatViewProps) {
  const { messages, isLoading, error, send, clearHistory } = useChat(agentId)
  const [input, setInput] = useState('')
  const bottomRef = useRef<HTMLDivElement>(null)
  const inputRef = useRef<HTMLTextAreaElement>(null)

  // Auto-scroll to bottom when new messages arrive
  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: 'smooth' })
  }, [messages])

  const handleSend = () => {
    const text = input.trim()
    if (!text) return
    send(text)
    setInput('')
    inputRef.current?.focus()
  }

  const handleKeyDown = (e: KeyboardEvent<HTMLTextAreaElement>) => {
    if (e.key === 'Enter' && !e.shiftKey) {
      e.preventDefault()
      handleSend()
    }
  }

  return (
    <div className="chat-view">
      {/* Header */}
      <div className="chat-header">
        <div className="chat-header-info">
          <span className="chat-header-name">{agentName}</span>
          <span className="chat-header-status">
            {isLoading ? '⚡ 回覆中...' : '● 在線'}
          </span>
        </div>
        <button className="chat-clear-btn" onClick={clearHistory} title="清除對話記錄">
          🗑 清除
        </button>
      </div>

      {/* Messages */}
      <div className="chat-messages">
        {messages.length === 0 && (
          <div className="chat-empty">
            <div className="chat-empty-icon">💬</div>
            <div className="chat-empty-text">開始與 {agentName} 對話</div>
          </div>
        )}

        {messages.map(msg => (
          <div
            key={msg.id}
            className={`message-row${msg.role === 'user' ? ' message-row--user' : ' message-row--agent'}`}
          >
            {msg.role === 'assistant' && (
              <div className="message-avatar">
                <span>⚡</span>
              </div>
            )}

            <div className="message-body">
              {msg.role === 'assistant' && (
                <div className="message-sender">{agentName}</div>
              )}

              <div className={`message-bubble${msg.role === 'user' ? ' message-bubble--user' : ' message-bubble--agent'}`}>
                {msg.content || (msg.isStreaming ? '' : '...')}
                {msg.isStreaming && (
                  msg.content ? <StreamingCursor /> : (
                    <span className="streaming-dots">
                      <span>.</span><span>.</span><span>.</span>
                    </span>
                  )
                )}
              </div>

              {msg.ticketRef && <TicketBadge ticketRef={msg.ticketRef} />}

              <div className="message-time">
                {new Date(msg.timestamp).toLocaleTimeString('zh-TW', { hour: '2-digit', minute: '2-digit' })}
              </div>
            </div>

            {msg.role === 'user' && (
              <div className="message-avatar message-avatar--user">
                <span>我</span>
              </div>
            )}
          </div>
        ))}

        {error && (
          <div className="chat-error">
            ⚠️ {error}
          </div>
        )}

        <div ref={bottomRef} />
      </div>

      {/* Input */}
      <div className="chat-input-area">
        <textarea
          ref={inputRef}
          className="chat-input"
          value={input}
          onChange={e => setInput(e.target.value)}
          onKeyDown={handleKeyDown}
          placeholder={`傳訊給 ${agentName}... (Enter 送出，Shift+Enter 換行)`}
          rows={1}
          disabled={isLoading}
        />
        <button
          className="chat-send-btn"
          onClick={handleSend}
          disabled={isLoading || !input.trim()}
        >
          {isLoading ? '⏳' : '➤'}
        </button>
      </div>
    </div>
  )
}
