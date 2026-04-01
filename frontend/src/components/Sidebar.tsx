import React from 'react'

export interface Contact {
  id: string
  name: string
  isAgent: boolean
  isOnline: boolean
  lastMessage?: string
  timestamp?: string
  unread?: number
}

interface SidebarProps {
  contacts: Contact[]
  activeId: string
  onSelect: (id: string) => void
}

function getInitials(name: string): string {
  return name
    .split('')
    .filter(c => /[\u4e00-\u9fa5a-zA-Z]/.test(c))
    .slice(0, 2)
    .join('')
}

export default function Sidebar({ contacts, activeId, onSelect }: SidebarProps) {
  return (
    <aside className="sidebar">
      <div className="sidebar-header">
        <div className="sidebar-logo">
          <span className="sidebar-logo-icon">💬</span>
          <span className="sidebar-logo-text">好說</span>
        </div>
        <div className="sidebar-subtitle">HaoShuo</div>
      </div>

      <div className="sidebar-section-label">對話</div>

      <ul className="contact-list">
        {contacts.map(contact => (
          <li
            key={contact.id}
            className={`contact-item${contact.id === activeId ? ' contact-item--active' : ''}`}
            onClick={() => onSelect(contact.id)}
          >
            <div className="contact-avatar-wrap">
              {contact.isAgent ? (
                <div className="contact-avatar contact-avatar--agent">
                  <span>⚡</span>
                </div>
              ) : (
                <div className="contact-avatar contact-avatar--human">
                  {getInitials(contact.name)}
                </div>
              )}
              <span className={`contact-status-dot${contact.isOnline ? ' contact-status-dot--online' : ''}`} />
            </div>

            <div className="contact-info">
              <div className="contact-name-row">
                <span className="contact-name">{contact.name}</span>
                {contact.timestamp && (
                  <span className="contact-time">{contact.timestamp}</span>
                )}
              </div>
              <div className="contact-last-row">
                <span className="contact-last">{contact.lastMessage ?? ''}</span>
                {contact.unread ? (
                  <span className="contact-unread">{contact.unread}</span>
                ) : null}
              </div>
            </div>
          </li>
        ))}
      </ul>

      <div className="sidebar-footer">
        <div className="sidebar-user">
          <div className="contact-avatar contact-avatar--human">我</div>
          <span className="sidebar-username">使用者</span>
        </div>
      </div>
    </aside>
  )
}
