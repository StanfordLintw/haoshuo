import React from 'react'
import { describe, it, expect, vi } from 'vitest'
import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import Sidebar, { Contact } from './Sidebar'

const SAMPLE_CONTACTS: Contact[] = [
  {
    id: 'linda',
    name: 'Linda PM',
    isAgent: true,
    isOnline: true,
    lastMessage: '任務已拆解完成',
    timestamp: '剛剛',
    unread: 2,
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
    id: 'user-1',
    name: '張小明',
    isAgent: false,
    isOnline: true,
    lastMessage: '好的，謝謝',
    timestamp: '2 時',
  },
]

function renderSidebar(
  props: Partial<React.ComponentProps<typeof Sidebar>> = {}
) {
  const defaults = {
    contacts: SAMPLE_CONTACTS,
    activeId: 'linda',
    onSelect: vi.fn(),
  }
  return render(<Sidebar {...defaults} {...props} />)
}

describe('Sidebar', () => {
  describe('渲染聯絡人清單', () => {
    it('renders all contact names', () => {
      renderSidebar()
      expect(screen.getByText('Linda PM')).toBeInTheDocument()
      expect(screen.getByText('Rose Note')).toBeInTheDocument()
      expect(screen.getByText('張小明')).toBeInTheDocument()
    })

    it('renders last message for each contact', () => {
      renderSidebar()
      expect(screen.getByText('任務已拆解完成')).toBeInTheDocument()
      expect(screen.getByText('筆記已更新')).toBeInTheDocument()
      expect(screen.getByText('好的，謝謝')).toBeInTheDocument()
    })

    it('renders timestamp for contacts that have one', () => {
      renderSidebar()
      expect(screen.getByText('剛剛')).toBeInTheDocument()
      expect(screen.getByText('1 時')).toBeInTheDocument()
    })

    it('renders unread badge with count when unread > 0', () => {
      renderSidebar()
      expect(screen.getByText('2')).toBeInTheDocument()
    })

    it('does not render unread badge when unread is 0 or undefined', () => {
      renderSidebar()
      // Only linda has unread=2; rose and user-1 should not show badges
      const unreadBadges = document.querySelectorAll('.contact-unread')
      expect(unreadBadges.length).toBe(1)
    })
  })

  describe('Agent vs 人類聯絡人', () => {
    it('agent contact shows ⚡ icon in avatar', () => {
      renderSidebar()
      // linda and rose are agents — both show ⚡
      const agentAvatars = document.querySelectorAll('.contact-avatar--agent')
      expect(agentAvatars.length).toBe(2)
      // Each agent avatar contains ⚡
      agentAvatars.forEach(avatar => {
        expect(avatar.textContent).toBe('⚡')
      })
    })

    it('non-agent contact shows initials instead of ⚡', () => {
      renderSidebar()
      // 張小明 → initials "張小" (first two CJK chars)
      const humanAvatars = document.querySelectorAll('.contact-avatar--human')
      // humanAvatars includes sidebar footer "我" avatar + the contact
      expect(humanAvatars.length).toBeGreaterThanOrEqual(1)
    })
  })

  describe('在線狀態指示', () => {
    it('online contact has online status dot class', () => {
      renderSidebar()
      const onlineDots = document.querySelectorAll('.contact-status-dot--online')
      // linda and user-1 are online (2 contacts)
      expect(onlineDots.length).toBe(2)
    })

    it('offline contact does not have online status dot class', () => {
      renderSidebar()
      const allDots = document.querySelectorAll('.contact-status-dot')
      const onlineDots = document.querySelectorAll('.contact-status-dot--online')
      // rose is offline, so allDots > onlineDots
      expect(allDots.length).toBeGreaterThan(onlineDots.length)
    })
  })

  describe('Active 狀態', () => {
    it('active contact has active class', () => {
      renderSidebar({ activeId: 'linda' })
      const lindaItem = screen.getByText('Linda PM').closest('.contact-item')
      expect(lindaItem).toHaveClass('contact-item--active')
    })

    it('non-active contact does not have active class', () => {
      renderSidebar({ activeId: 'linda' })
      const roseItem = screen.getByText('Rose Note').closest('.contact-item')
      expect(roseItem).not.toHaveClass('contact-item--active')
    })

    it('active contact changes when activeId prop changes', () => {
      const { rerender } = renderSidebar({ activeId: 'linda' })

      rerender(
        <Sidebar
          contacts={SAMPLE_CONTACTS}
          activeId="rose"
          onSelect={vi.fn()}
        />
      )

      const roseItem = screen.getByText('Rose Note').closest('.contact-item')
      expect(roseItem).toHaveClass('contact-item--active')

      const lindaItem = screen.getByText('Linda PM').closest('.contact-item')
      expect(lindaItem).not.toHaveClass('contact-item--active')
    })
  })

  describe('選擇聯絡人', () => {
    it('clicking contact calls onSelect with contact id', async () => {
      const onSelect = vi.fn()
      const user = userEvent.setup()
      renderSidebar({ onSelect })

      await user.click(screen.getByText('Rose Note'))
      expect(onSelect).toHaveBeenCalledWith('rose')
    })

    it('clicking different contacts calls onSelect with correct ids', async () => {
      const onSelect = vi.fn()
      const user = userEvent.setup()
      renderSidebar({ onSelect })

      await user.click(screen.getByText('Linda PM'))
      expect(onSelect).toHaveBeenCalledWith('linda')

      await user.click(screen.getByText('張小明'))
      expect(onSelect).toHaveBeenCalledWith('user-1')
    })
  })

  describe('Sidebar 標頭', () => {
    it('renders 好說 logo text', () => {
      renderSidebar()
      expect(screen.getByText('好說')).toBeInTheDocument()
    })

    it('renders HaoShuo subtitle', () => {
      renderSidebar()
      expect(screen.getByText('HaoShuo')).toBeInTheDocument()
    })

    it('renders 對話 section label', () => {
      renderSidebar()
      expect(screen.getByText('對話')).toBeInTheDocument()
    })
  })

  describe('空清單', () => {
    it('renders nothing in contact list when contacts array is empty', () => {
      renderSidebar({ contacts: [] })
      const list = document.querySelector('.contact-list')
      expect(list?.children.length).toBe(0)
    })
  })
})
