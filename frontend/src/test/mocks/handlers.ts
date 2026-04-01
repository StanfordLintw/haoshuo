import { http, HttpResponse } from 'msw'

export const handlers = [
  http.post('/api/chat/send', () => {
    return HttpResponse.json({
      agentId: 'linda',
      content: '收到！',
      conversationId: 'test-conv-1',
      timestamp: Date.now(),
    })
  }),

  http.post('/api/chat/stream', () => {
    // SSE stream mock — return a simple done response
    return HttpResponse.json({}, { status: 200 })
  }),

  http.delete('/api/chat/history/:conversationId', () => {
    return new HttpResponse(null, { status: 204 })
  }),

  http.get('/api/kanban', () => {
    return HttpResponse.json([
      {
        id: 'card-1',
        title: '測試卡片',
        priority: 'High',
        status: 'To Do',
        createdAt: new Date().toISOString(),
      },
      {
        id: 'card-2',
        title: '進行中任務',
        priority: 'Medium',
        status: 'In Progress',
        createdAt: new Date().toISOString(),
      },
      {
        id: 'card-3',
        title: '已完成任務',
        priority: 'Low',
        status: 'Done',
        createdAt: new Date().toISOString(),
      },
    ])
  }),

  http.post('/api/kanban/cards', async ({ request }) => {
    const body = await request.json() as { title: string; priority: string }
    return HttpResponse.json({
      id: 'card-new',
      title: body.title ?? '新卡',
      priority: body.priority ?? 'Medium',
      status: 'To Do',
      createdAt: new Date().toISOString(),
    })
  }),

  http.put('/api/kanban/cards/:id/move', async ({ params, request }) => {
    const body = await request.json() as { status: string }
    return HttpResponse.json({
      id: params.id,
      title: '測試卡片',
      priority: 'High',
      status: body.status ?? 'In Progress',
      createdAt: new Date().toISOString(),
    })
  }),
]
