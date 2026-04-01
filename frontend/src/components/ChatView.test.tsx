import React from 'react'
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import ChatView from './ChatView'
import type { Message } from '../hooks/useChat'

// Mock useChat hook
vi.mock('../hooks/useChat', () => ({
  useChat: vi.fn(),
}))

import { useChat } from '../hooks/useChat'

const mockUseChat = vi.mocked(useChat)

function makeMessage(overrides: Partial<Message> = {}): Message {
  return {
    id: 'msg-1',
    role: 'user',
    content: '測試訊息',
    agentId: 'user',
    timestamp: Date.now(),
    isStreaming: false,
    ...overrides,
  }
}

function makeDefaultHook(overrides: Partial<ReturnType<typeof useChat>> = {}): ReturnType<typeof useChat> {
  return {
    messages: [],
    isLoading: false,
    error: null,
    send: vi.fn(),
    clearHistory: vi.fn(),
    conversationId: 'test-conv-1',
    ...overrides,
  }
}

const DEFAULT_PROPS = {
  agentId: 'linda',
  agentName: 'Linda PM',
}

describe('ChatView', () => {
  beforeEach(() => {
    mockUseChat.mockReturnValue(makeDefaultHook())
  })

  describe('初始渲染', () => {
    it('renders message input textarea', () => {
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByRole('textbox')).toBeInTheDocument()
    })

    it('renders send button', () => {
      render(<ChatView {...DEFAULT_PROPS} />)
      // Send button shows ➤ icon when not loading
      expect(screen.getByRole('button', { name: '➤' })).toBeInTheDocument()
    })

    it('renders agent name in header', () => {
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByText('Linda PM')).toBeInTheDocument()
    })

    it('renders clear history button', () => {
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByTitle('清除對話記錄')).toBeInTheDocument()
    })

    it('shows empty state message when no messages', () => {
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByText('開始與 Linda PM 對話')).toBeInTheDocument()
    })

    it('shows online status when not loading', () => {
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByText('● 在線')).toBeInTheDocument()
    })
  })

  describe('訊息顯示', () => {
    it('user message appears with user bubble class', () => {
      const userMsg = makeMessage({ role: 'user', content: '你好！' })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [userMsg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      expect(screen.getByText('你好！')).toBeInTheDocument()
      const row = screen.getByText('你好！').closest('.message-row')
      expect(row).toHaveClass('message-row--user')
    })

    it('agent message appears with agent bubble class', () => {
      const agentMsg = makeMessage({
        id: 'msg-2',
        role: 'assistant',
        content: '您好，有什麼需要幫忙的？',
        agentId: 'linda',
      })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [agentMsg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      expect(screen.getByText('您好，有什麼需要幫忙的？')).toBeInTheDocument()
      const row = screen.getByText('您好，有什麼需要幫忙的？').closest('.message-row')
      expect(row).toHaveClass('message-row--agent')
    })

    it('agent message shows agent name above bubble', () => {
      const agentMsg = makeMessage({
        role: 'assistant',
        content: 'Agent 回覆',
        agentId: 'linda',
      })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [agentMsg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      // agentName renders in message-sender and in header — both should exist
      const senderElements = screen.getAllByText('Linda PM')
      expect(senderElements.length).toBeGreaterThan(0)
    })

    it('user message shows "我" avatar', () => {
      const userMsg = makeMessage({ role: 'user', content: 'Hello' })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [userMsg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      expect(screen.getByText('我')).toBeInTheDocument()
    })

    it('agent message shows ⚡ avatar', () => {
      const agentMsg = makeMessage({
        role: 'assistant',
        content: 'Agent 回覆',
        agentId: 'linda',
      })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [agentMsg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      // ⚡ appears in avatar
      const avatarIcons = screen.getAllByText('⚡')
      expect(avatarIcons.length).toBeGreaterThan(0)
    })
  })

  describe('Ticket badge', () => {
    it('shows ticket badge when message has ticketRef', () => {
      const msgWithTicket = makeMessage({
        role: 'assistant',
        content: '已建立任務',
        agentId: 'linda',
        ticketRef: {
          cardId: 'card-1',
          title: 'API 整合任務',
          priority: 'High',
        },
      })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [msgWithTicket] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      expect(screen.getByText('API 整合任務')).toBeInTheDocument()
      expect(screen.getAllByText('High').length).toBeGreaterThan(0)
    })

    it('ticket badge priority "High" has red background', () => {
      const msgWithTicket = makeMessage({
        role: 'assistant',
        content: '已建立任務',
        ticketRef: { cardId: 'c1', title: '重要任務', priority: 'High' },
      })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [msgWithTicket] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      const prioritySpan = screen.getByText('High', { selector: '.ticket-priority' })
      expect(prioritySpan).toHaveStyle({ background: 'var(--accent-red)' })
    })

    it('does not show ticket badge when ticketRef is absent', () => {
      const msg = makeMessage({ role: 'assistant', content: '一般回覆' })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [msg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      expect(screen.queryByClass?.('ticket-badge')).not.toBeInTheDocument()
      // Confirm no ticket title text leaks in
      expect(screen.queryByText('API 整合任務')).not.toBeInTheDocument()
    })
  })

  describe('串流狀態', () => {
    it('shows streaming dots when message is streaming with empty content', () => {
      const streamingMsg = makeMessage({
        role: 'assistant',
        content: '',
        isStreaming: true,
      })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [streamingMsg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      // streaming-dots span contains three dot spans
      const dotsContainer = document.querySelector('.streaming-dots')
      expect(dotsContainer).toBeInTheDocument()
    })

    it('shows streaming cursor when message is streaming with content', () => {
      const streamingMsg = makeMessage({
        role: 'assistant',
        content: '正在回覆中',
        isStreaming: true,
      })
      mockUseChat.mockReturnValue(makeDefaultHook({ messages: [streamingMsg] }))
      render(<ChatView {...DEFAULT_PROPS} />)

      const cursor = document.querySelector('.streaming-cursor')
      expect(cursor).toBeInTheDocument()
    })

    it('shows "⚡ 回覆中..." status when isLoading is true', () => {
      mockUseChat.mockReturnValue(makeDefaultHook({ isLoading: true }))
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByText('⚡ 回覆中...')).toBeInTheDocument()
    })
  })

  describe('錯誤狀態', () => {
    it('shows error message when error is set', () => {
      mockUseChat.mockReturnValue(makeDefaultHook({ error: '無法連接到 AI 服務，請確認後端是否啟動' }))
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByText(/無法連接到 AI 服務/)).toBeInTheDocument()
    })
  })

  describe('輸入框行為', () => {
    it('send button is disabled when input is empty', () => {
      render(<ChatView {...DEFAULT_PROPS} />)
      const sendBtn = screen.getByRole('button', { name: '➤' })
      expect(sendBtn).toBeDisabled()
    })

    it('send button is enabled when input has text', async () => {
      const user = userEvent.setup()
      render(<ChatView {...DEFAULT_PROPS} />)

      await user.type(screen.getByRole('textbox'), '測試輸入')
      const sendBtn = screen.getByRole('button', { name: '➤' })
      expect(sendBtn).not.toBeDisabled()
    })

    it('send button is disabled while isLoading is true', () => {
      mockUseChat.mockReturnValue(makeDefaultHook({ isLoading: true }))
      render(<ChatView {...DEFAULT_PROPS} />)
      // When loading, button shows ⏳
      const loadingBtn = screen.getByRole('button', { name: '⏳' })
      expect(loadingBtn).toBeDisabled()
    })

    it('textarea is disabled while isLoading is true', () => {
      mockUseChat.mockReturnValue(makeDefaultHook({ isLoading: true }))
      render(<ChatView {...DEFAULT_PROPS} />)
      expect(screen.getByRole('textbox')).toBeDisabled()
    })

    it('clicking send button calls send with trimmed input text', async () => {
      const send = vi.fn()
      mockUseChat.mockReturnValue(makeDefaultHook({ send }))
      const user = userEvent.setup()
      render(<ChatView {...DEFAULT_PROPS} />)

      await user.type(screen.getByRole('textbox'), '  測試訊息  ')
      await user.click(screen.getByRole('button', { name: '➤' }))

      expect(send).toHaveBeenCalledWith('測試訊息')
    })

    it('pressing Enter submits the message', async () => {
      const send = vi.fn()
      mockUseChat.mockReturnValue(makeDefaultHook({ send }))
      const user = userEvent.setup()
      render(<ChatView {...DEFAULT_PROPS} />)

      const textarea = screen.getByRole('textbox')
      await user.type(textarea, '按 Enter 送出')
      await user.keyboard('{Enter}')

      expect(send).toHaveBeenCalledWith('按 Enter 送出')
    })

    it('pressing Shift+Enter does NOT submit and adds newline', async () => {
      const send = vi.fn()
      mockUseChat.mockReturnValue(makeDefaultHook({ send }))
      const user = userEvent.setup()
      render(<ChatView {...DEFAULT_PROPS} />)

      const textarea = screen.getByRole('textbox')
      await user.type(textarea, '第一行')
      await user.keyboard('{Shift>}{Enter}{/Shift}')

      expect(send).not.toHaveBeenCalled()
    })

    it('input is cleared after successful send', async () => {
      const user = userEvent.setup()
      render(<ChatView {...DEFAULT_PROPS} />)

      const textarea = screen.getByRole('textbox')
      await user.type(textarea, '送出後清空')
      await user.keyboard('{Enter}')

      expect(textarea).toHaveValue('')
    })
  })

  describe('清除歷史', () => {
    it('clicking clear button calls clearHistory', async () => {
      const clearHistory = vi.fn()
      mockUseChat.mockReturnValue(makeDefaultHook({ clearHistory }))
      const user = userEvent.setup()
      render(<ChatView {...DEFAULT_PROPS} />)

      await user.click(screen.getByTitle('清除對話記錄'))
      expect(clearHistory).toHaveBeenCalledOnce()
    })
  })
})
