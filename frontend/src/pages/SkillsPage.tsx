import React, { useState } from 'react'
import { useSkills } from '../hooks/useSkills'
import { Skill } from '../api/skills'

interface SkillCardProps {
  skill: Skill
  onToggle: (id: string) => void
}

function SkillCard({ skill, onToggle }: SkillCardProps) {
  return (
    <div className="skill-card">
      <div className="skill-card-icon">{skill.iconEmoji}</div>
      <div className="skill-card-body">
        <div className="skill-card-header">
          <span className="skill-card-name">{skill.name}</span>
          <span className="skill-card-category-badge">{skill.category}</span>
        </div>
        <p className="skill-card-desc">{skill.description}</p>
        <div className="skill-card-meta">
          <span className="skill-card-author">{skill.author}</span>
          <span className="skill-card-rating">⭐ {skill.rating.toFixed(1)}</span>
          <span className="skill-card-installs">{skill.installCount.toLocaleString()} 次安裝</span>
        </div>
      </div>
      <div className="skill-card-action">
        <button
          className={`skill-install-btn${skill.installed ? ' skill-install-btn--installed' : ''}`}
          onClick={() => onToggle(skill.id)}
        >
          {skill.installed ? '✓ 已安裝' : '安裝'}
        </button>
      </div>
    </div>
  )
}

export default function SkillsPage() {
  const { skills, loading, activeCategory, setActiveCategory, toggleInstall, categories } = useSkills()
  const [searchQuery, setSearchQuery] = useState('')

  const visibleSkills = searchQuery.trim()
    ? skills.filter(s =>
        s.name.toLowerCase().includes(searchQuery.toLowerCase()) ||
        s.description.toLowerCase().includes(searchQuery.toLowerCase()) ||
        s.tags.some(t => t.toLowerCase().includes(searchQuery.toLowerCase()))
      )
    : skills

  return (
    <div className="skills-page">
      <div className="skills-header">
        <h1 className="skills-title">Skills 市集</h1>
        <input
          className="skills-search"
          placeholder="搜尋 Skills..."
          value={searchQuery}
          onChange={e => setSearchQuery(e.target.value)}
        />
      </div>

      <div className="skills-categories">
        {categories.map(cat => (
          <button
            key={cat}
            className={`skills-cat-tab${activeCategory === cat ? ' skills-cat-tab--active' : ''}`}
            onClick={() => {
              setActiveCategory(cat)
              setSearchQuery('')
            }}
          >
            {cat}
          </button>
        ))}
      </div>

      {loading ? (
        <div className="skills-loading">載入中...</div>
      ) : (
        <div className="skills-grid">
          {visibleSkills.length === 0 ? (
            <div className="skills-empty">找不到符合的 Skills</div>
          ) : (
            visibleSkills.map(skill => (
              <SkillCard key={skill.id} skill={skill} onToggle={toggleInstall} />
            ))
          )}
        </div>
      )}
    </div>
  )
}
