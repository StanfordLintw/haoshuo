const BASE_URL = '/api/chat'

export interface ChatResponse {
  content: string
  agentId: string
  conversationId: string
  timestamp: number
  ticketRef?: {
    cardId: string
    title: string
    priority: string
  }
}

export interface SendMessageParams {
  agentId: string
  message: string
  conversationId: string
}

export async function sendMessage(params: SendMessageParams): Promise<ChatResponse> {
  const res = await fetch(`${BASE_URL}/send`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(params),
  })
  if (!res.ok) {
    throw new Error(`HTTP error: ${res.status}`)
  }
  return res.json()
}

export async function* streamMessage(params: SendMessageParams): AsyncIterable<string> {
  const res = await fetch(`${BASE_URL}/stream`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(params),
  })

  if (!res.ok) {
    throw new Error(`HTTP error: ${res.status}`)
  }

  const reader = res.body?.getReader()
  if (!reader) throw new Error('No response body')

  const decoder = new TextDecoder()
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    if (done) break

    buffer += decoder.decode(value, { stream: true })
    const lines = buffer.split('\n')
    buffer = lines.pop() ?? ''

    for (const line of lines) {
      if (line.startsWith('data: ')) {
        const data = line.slice(6).trim()
        if (data === '[DONE]') return
        try {
          const parsed = JSON.parse(data)
          if (parsed.delta) yield parsed.delta
        } catch {
          // ignore parse errors
        }
      }
    }
  }
}

export async function clearHistory(conversationId: string): Promise<void> {
  await fetch(`${BASE_URL}/history/${conversationId}`, {
    method: 'DELETE',
  })
}
