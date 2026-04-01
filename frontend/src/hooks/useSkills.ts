import { useState, useEffect, useCallback, useMemo } from 'react'
import { Skill, getSkills, installSkill } from '../api/skills'

// 示範資料（後端不通時使用）
const DEMO_SKILLS: Skill[] = [
  {
    id: 'search-pro',
    name: 'Search Pro',
    description: '智慧搜尋引擎，整合多來源資料，快速找到你需要的資訊。',
    category: '搜尋',
    tags: ['搜尋', '效率'],
    author: 'Arinova',
    installCount: 1240,
    rating: 4.8,
    installed: false,
    iconEmoji: '🔍',
  },
  {
    id: 'auto-dispatch',
    name: '自動派工',
    description: '根據對話內容自動分配任務給對應 Agent，省去手動操作。',
    category: '自動化',
    tags: ['自動化', 'Agent'],
    author: 'Arinova',
    installCount: 987,
    rating: 4.6,
    installed: false,
    iconEmoji: '🤖',
  },
  {
    id: 'care-note',
    name: '貼心筆記',
    description: '自動記錄對話重點，生成摘要，讓你不再漏掉重要訊息。',
    category: '效率',
    tags: ['筆記', '效率'],
    author: 'Arinova',
    installCount: 2130,
    rating: 4.9,
    installed: true,
    iconEmoji: '💝',
  },
  {
    id: 'kanban-sync',
    name: 'Kanban Sync',
    description: '即時同步看板狀態，支援多裝置協作與 WebSocket 推播。',
    category: '自動化',
    tags: ['看板', '同步'],
    author: 'HDLAB',
    installCount: 654,
    rating: 4.5,
    installed: true,
    iconEmoji: '📋',
  },
  {
    id: 'creative-writer',
    name: 'Creative Writer',
    description: '創意文案生成助手，支援多種風格與語氣，讓內容創作更輕鬆。',
    category: '創作',
    tags: ['創作', '文案'],
    author: 'Arinova',
    installCount: 876,
    rating: 4.7,
    installed: false,
    iconEmoji: '✍️',
  },
  {
    id: 'data-analyst',
    name: 'Data Analyst',
    description: '數據分析 Skill，從 Google Sheets 提取數據並生成洞察報告。',
    category: '效率',
    tags: ['數據', '分析'],
    author: 'HDLAB',
    installCount: 432,
    rating: 4.4,
    installed: false,
    iconEmoji: '📊',
  },
]

export function useSkills() {
  const [skills, setSkills] = useState<Skill[]>([])
  const [loading, setLoading] = useState(true)
  const [activeCategory, setActiveCategory] = useState<string>('全部')

  const fetchSkills = useCallback(async () => {
    setLoading(true)
    try {
      const data = await getSkills()
      setSkills(data)
    } catch {
      // 後端不通時使用示範資料
      setSkills(DEMO_SKILLS)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    fetchSkills()
  }, [fetchSkills])

  const toggleInstall = useCallback(async (id: string) => {
    const skill = skills.find(s => s.id === id)
    if (!skill) return

    // Optimistic update
    setSkills(prev =>
      prev.map(s => s.id === id ? { ...s, installed: !s.installed } : s)
    )

    try {
      const updated = await installSkill(id)
      setSkills(prev => prev.map(s => s.id === id ? updated : s))
    } catch {
      // Keep optimistic update (offline-friendly)
    }
  }, [skills])

  const categories = useMemo(() => {
    const cats = Array.from(new Set(skills.map(s => s.category)))
    return ['全部', ...cats]
  }, [skills])

  const filteredSkills = useMemo(() => {
    if (activeCategory === '全部') return skills
    return skills.filter(s => s.category === activeCategory)
  }, [skills, activeCategory])

  return {
    skills: filteredSkills,
    loading,
    activeCategory,
    setActiveCategory,
    toggleInstall,
    categories,
  }
}
