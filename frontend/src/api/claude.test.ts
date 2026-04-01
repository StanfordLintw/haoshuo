import { describe, it, expect, vi, beforeAll, afterEach, afterAll } from 'vitest'
import { http, HttpResponse } from 'msw'
import { setupServer } from 'msw/node'
import { sendMessage, clearHistory } from './claude'
import type { SendMessageParams } from './claude'

// Local MSW server for claude API unit tests
// (supplements the global server in setup.ts with fine-grained overrides)
const server = setupServer(
  http.post('/api/chat/send', () => {
    return HttpResponse.json({
      agentId: 'linda',
      content: '收到！我是 Linda。',
      conversationId: 'test-conv-1',
      timestamp: 1700000000000,
    })
  }),

  http.delete('/api/chat/history/:conversationId', () => {
    return new HttpResponse(null, { status: 204 })
  }),
)

beforeAll(() => server.listen({ onUnhandledRequest: 'bypass' }))
afterEach(() => server.resetHandlers())
afterAll(() => server.close())

const BASE_PARAMS: SendMessageParams = {
  agentId: 'linda',
  message: '你好',
  conversationId: 'test-conv-1',
}

describe('claude API', () => {
  describe('sendMessage', () => {
    it('sendMessage_shouldReturnChatResponse', async () => {
      const result = await sendMessage(BASE_PARAMS)

      expect(result).toMatchObject({
        agentId: 'linda',
        content: '收到！我是 Linda。',
        conversationId: 'test-conv-1',
        timestamp: 1700000000000,
      })
    })

    it('returns content string from response', async () => {
      const result = await sendMessage(BASE_PARAMS)
      expect(typeof result.content).toBe('string')
      expect(result.content.length).toBeGreaterThan(0)
    })

    it('returns conversationId from response', async () => {
      const result = await sendMessage(BASE_PARAMS)
      expect(result.conversationId).toBe('test-conv-1')
    })

    it('returns agentId matching the request', async () => {
      const result = await sendMessage(BASE_PARAMS)
      expect(result.agentId).toBe('linda')
    })

    it('sendMessage_withBlankMessage_shouldReject when server returns 400', async () => {
      server.use(
        http.post('/api/chat/send', () => {
          return new HttpResponse(null, { status: 400 })
        })
      )

      await expect(sendMessage({ ...BASE_PARAMS, message: '' })).rejects.toThrow('HTTP error: 400')
    })

    it('rejects when server returns 500', async () => {
      server.use(
        http.post('/api/chat/send', () => {
          return new HttpResponse(null, { status: 500 })
        })
      )

      await expect(sendMessage(BASE_PARAMS)).rejects.toThrow('HTTP error: 500')
    })

    it('sends correct agentId in request body', async () => {
      let capturedBody: SendMessageParams | null = null

      server.use(
        http.post('/api/chat/send', async ({ request }) => {
          capturedBody = await request.json() as SendMessageParams
          return HttpResponse.json({
            agentId: 'linda',
            content: 'ok',
            conversationId: 'test-conv-1',
            timestamp: Date.now(),
          })
        })
      )

      await sendMessage({ agentId: 'dashi', message: '設計 API', conversationId: 'conv-2' })

      expect(capturedBody).toMatchObject({
        agentId: 'dashi',
        message: '設計 API',
        conversationId: 'conv-2',
      })
    })

    it('optionally returns ticketRef when provided by server', async () => {
      server.use(
        http.post('/api/chat/send', () => {
          return HttpResponse.json({
            agentId: 'linda',
            content: '已建立任務',
            conversationId: 'test-conv-1',
            timestamp: Date.now(),
            ticketRef: {
              cardId: 'card-99',
              title: '新任務',
              priority: 'High',
            },
          })
        })
      )

      const result = await sendMessage(BASE_PARAMS)
      expect(result.ticketRef).toMatchObject({
        cardId: 'card-99',
        title: '新任務',
        priority: 'High',
      })
    })
  })

  describe('clearHistory', () => {
    it('clearHistory_shouldCallDeleteEndpoint', async () => {
      let deleteCalled = false
      let capturedConvId = ''

      server.use(
        http.delete('/api/chat/history/:conversationId', ({ params }) => {
          deleteCalled = true
          capturedConvId = params.conversationId as string
          return new HttpResponse(null, { status: 204 })
        })
      )

      await clearHistory('conv-abc')

      expect(deleteCalled).toBe(true)
      expect(capturedConvId).toBe('conv-abc')
    })

    it('resolves without throwing on 204 response', async () => {
      await expect(clearHistory('any-conv-id')).resolves.toBeUndefined()
    })

    it('sends DELETE to correct endpoint with conversationId', async () => {
      let requestUrl = ''

      server.use(
        http.delete('/api/chat/history/:conversationId', ({ request }) => {
          requestUrl = request.url
          return new HttpResponse(null, { status: 204 })
        })
      )

      await clearHistory('my-conv-123')

      expect(requestUrl).toContain('my-conv-123')
    })
  })
})
