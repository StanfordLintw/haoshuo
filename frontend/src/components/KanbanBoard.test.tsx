import React from 'react'
import { describe, it, expect, vi, beforeEach } from 'vitest'
import { render, screen, fireEvent, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import KanbanBoard from './KanbanBoard'
import type { KanbanCard, KanbanStatus } from '../hooks/useKanban'

// Mock useKanban hook
vi.mock('../hooks/useKanban', () => ({
  useKanban: vi.fn(),
}))

import { useKanban } from '../hooks/useKanban'

const mockUseKanban = vi.mocked(useKanban)

const COLUMNS: KanbanStatus[] = ['To Do', 'In Progress', 'Done']

const SAMPLE_CARDS: KanbanCard[] = [
  {
    id: 'card-1',
    title: '測試卡片',
    priority: 'High',
    status: 'To Do',
    createdAt: new Date('2025-01-01').toISOString(),
  },
  {
    id: 'card-2',
    title: '進行中任務',
    priority: 'Medium',
    status: 'In Progress',
    createdAt: new Date('2025-01-02').toISOString(),
  },
  {
    id: 'card-3',
    title: '已完成任務',
    priority: 'Low',
    status: 'Done',
    createdAt: new Date('2025-01-03').toISOString(),
  },
]

function makeDefaultHook(overrides: Partial<ReturnType<typeof useKanban>> = {}): ReturnType<typeof useKanban> {
  return {
    cards: SAMPLE_CARDS,
    columns: COLUMNS,
    isLoading: false,
    error: null,
    fetchBoard: vi.fn(),
    addCard: vi.fn(),
    moveCard: vi.fn(),
    ...overrides,
  }
}

describe('KanbanBoard', () => {
  beforeEach(() => {
    mockUseKanban.mockReturnValue(makeDefaultHook())
  })

  describe('欄位渲染', () => {
    it('renders three columns: To Do, In Progress, Done', () => {
      render(<KanbanBoard />)
      expect(screen.getByText('To Do')).toBeInTheDocument()
      expect(screen.getByText('In Progress')).toBeInTheDocument()
      expect(screen.getByText('Done')).toBeInTheDocument()
    })

    it('renders the board title "看板"', () => {
      render(<KanbanBoard />)
      expect(screen.getByText('看板')).toBeInTheDocument()
    })
  })

  describe('卡片渲染', () => {
    it('renders card title', () => {
      render(<KanbanBoard />)
      expect(screen.getByText('測試卡片')).toBeInTheDocument()
      expect(screen.getByText('進行中任務')).toBeInTheDocument()
      expect(screen.getByText('已完成任務')).toBeInTheDocument()
    })

    it('renders priority badges for each card', () => {
      render(<KanbanBoard />)
      expect(screen.getByText('High')).toBeInTheDocument()
      expect(screen.getByText('Medium')).toBeInTheDocument()
      expect(screen.getByText('Low')).toBeInTheDocument()
    })

    it('High priority badge has red background styling', () => {
      render(<KanbanBoard />)
      const highBadge = screen.getByText('High')
      // var(--accent-red) is set via inline style
      expect(highBadge).toHaveStyle({ background: 'var(--accent-red)' })
    })

    it('Medium priority badge has yellow background styling', () => {
      render(<KanbanBoard />)
      const mediumBadge = screen.getByText('Medium')
      expect(mediumBadge).toHaveStyle({ background: 'var(--accent-yellow)' })
    })

    it('Low priority badge has green background styling', () => {
      render(<KanbanBoard />)
      const lowBadge = screen.getByText('Low')
      expect(lowBadge).toHaveStyle({ background: 'var(--accent-green)' })
    })
  })

  describe('空欄位狀態', () => {
    it('empty column shows "無任務" text', () => {
      // Only one card in To Do, none in In Progress or Done
      mockUseKanban.mockReturnValue(makeDefaultHook({
        cards: [SAMPLE_CARDS[0]], // only To Do card
      }))
      render(<KanbanBoard />)
      // In Progress and Done should show empty state
      const emptyTexts = screen.getAllByText('無任務')
      expect(emptyTexts.length).toBe(2)
    })

    it('shows card count per column', () => {
      render(<KanbanBoard />)
      // Each column has 1 card, so count should show "1"
      const countBadges = screen.getAllByText('1')
      expect(countBadges.length).toBe(3)
    })
  })

  describe('移動卡片', () => {
    it('clicking card toggles move menu', async () => {
      const user = userEvent.setup()
      render(<KanbanBoard />)

      // Click the card to open menu
      const cardTitle = screen.getByText('測試卡片')
      await user.click(cardTitle)

      // Move button should appear — "To Do" -> next is "In Progress"
      expect(screen.getByText(/移至「In Progress」/)).toBeInTheDocument()
    })

    it('clicking move button calls moveCard with correct args', async () => {
      const moveCard = vi.fn()
      mockUseKanban.mockReturnValue(makeDefaultHook({ moveCard }))
      const user = userEvent.setup()
      render(<KanbanBoard />)

      // Click the "To Do" card to open its menu
      await user.click(screen.getByText('測試卡片'))

      // Click move button
      const moveBtn = screen.getByText(/移至「In Progress」/)
      await user.click(moveBtn)

      expect(moveCard).toHaveBeenCalledWith('card-1', 'In Progress')
    })

    it('clicking cancel button closes the menu', async () => {
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByText('測試卡片'))
      expect(screen.getByText(/移至「In Progress」/)).toBeInTheDocument()

      await user.click(screen.getByText('取消'))
      expect(screen.queryByText(/移至「In Progress」/)).not.toBeInTheDocument()
    })
  })

  describe('新增卡片表單', () => {
    it('clicking ＋ button shows add form', async () => {
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByTitle('新增卡片'))
      expect(screen.getByPlaceholderText('任務名稱...')).toBeInTheDocument()
    })

    it('add form has priority selector with High/Medium/Low options', async () => {
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByTitle('新增卡片'))
      const select = screen.getByRole('combobox')
      expect(select).toBeInTheDocument()
      expect(screen.getByRole('option', { name: 'High' })).toBeInTheDocument()
      expect(screen.getByRole('option', { name: 'Medium' })).toBeInTheDocument()
      expect(screen.getByRole('option', { name: 'Low' })).toBeInTheDocument()
    })

    it('add card form submits with title and selected priority', async () => {
      const addCard = vi.fn()
      mockUseKanban.mockReturnValue(makeDefaultHook({ addCard }))
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByTitle('新增卡片'))
      await user.type(screen.getByPlaceholderText('任務名稱...'), '新測試任務')
      await user.selectOptions(screen.getByRole('combobox'), 'High')
      await user.click(screen.getByText('新增'))

      expect(addCard).toHaveBeenCalledWith('新測試任務', 'High')
    })

    it('pressing Enter in title input submits the form', async () => {
      const addCard = vi.fn()
      mockUseKanban.mockReturnValue(makeDefaultHook({ addCard }))
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByTitle('新增卡片'))
      const input = screen.getByPlaceholderText('任務名稱...')
      await user.type(input, '按 Enter 新增任務{Enter}')

      expect(addCard).toHaveBeenCalledWith('按 Enter 新增任務', 'Medium')
    })

    it('add form closes after successful submit', async () => {
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByTitle('新增卡片'))
      await user.type(screen.getByPlaceholderText('任務名稱...'), '任務標題')
      await user.click(screen.getByText('新增'))

      expect(screen.queryByPlaceholderText('任務名稱...')).not.toBeInTheDocument()
    })

    it('empty title does not call addCard', async () => {
      const addCard = vi.fn()
      mockUseKanban.mockReturnValue(makeDefaultHook({ addCard }))
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByTitle('新增卡片'))
      await user.click(screen.getByText('新增'))

      expect(addCard).not.toHaveBeenCalled()
    })

    it('clicking cancel button in add form hides the form', async () => {
      const user = userEvent.setup()
      render(<KanbanBoard />)

      await user.click(screen.getByTitle('新增卡片'))
      expect(screen.getByPlaceholderText('任務名稱...')).toBeInTheDocument()

      await user.click(screen.getByText('取消'))
      expect(screen.queryByPlaceholderText('任務名稱...')).not.toBeInTheDocument()
    })
  })

  describe('載入與錯誤狀態', () => {
    it('shows loading indicator when isLoading is true', () => {
      mockUseKanban.mockReturnValue(makeDefaultHook({ isLoading: true, cards: [] }))
      render(<KanbanBoard />)
      expect(screen.getByText('載入中...')).toBeInTheDocument()
    })

    it('shows error message when error is set', () => {
      mockUseKanban.mockReturnValue(makeDefaultHook({ error: '無法載入看板資料' }))
      render(<KanbanBoard />)
      expect(screen.getByText(/無法載入看板資料/)).toBeInTheDocument()
    })
  })
})
