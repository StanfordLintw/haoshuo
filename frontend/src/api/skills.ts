export interface Skill {
  id: string
  name: string
  description: string
  category: string
  tags: string[]
  author: string
  installCount: number
  rating: number
  installed: boolean
  iconEmoji: string
}

export async function getSkills(category?: string): Promise<Skill[]> {
  const params = category && category !== '全部' ? `?category=${encodeURIComponent(category)}` : ''
  const res = await fetch(`/api/skills${params}`)
  if (!res.ok) throw new Error(`HTTP error: ${res.status}`)
  return res.json()
}

export async function installSkill(id: string): Promise<Skill> {
  const res = await fetch(`/api/skills/${id}/install`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
  })
  if (!res.ok) throw new Error(`HTTP error: ${res.status}`)
  return res.json()
}
