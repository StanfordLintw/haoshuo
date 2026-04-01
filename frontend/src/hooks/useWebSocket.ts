import { useEffect, useRef } from 'react'
import { Client } from '@stomp/stompjs'

type MessageHandler = (data: unknown) => void

export function useWebSocket(topic: string, onMessage: MessageHandler) {
  const clientRef = useRef<Client | null>(null)
  // Keep a stable ref to onMessage so topic dep changes don't re-subscribe
  const onMessageRef = useRef<MessageHandler>(onMessage)
  onMessageRef.current = onMessage

  useEffect(() => {
    const brokerURL = `ws://${window.location.host}/ws`

    const client = new Client({
      brokerURL,
      reconnectDelay: 5000,
      onConnect: () => {
        client.subscribe(topic, (msg) => {
          try {
            onMessageRef.current(JSON.parse(msg.body))
          } catch {
            onMessageRef.current(msg.body)
          }
        })
      },
      onStompError: (frame) => {
        console.warn('[useWebSocket] STOMP error:', frame.headers['message'])
      },
      onDisconnect: () => {
        console.info('[useWebSocket] disconnected from', topic)
      },
    })

    client.activate()
    clientRef.current = client

    return () => {
      client.deactivate()
      clientRef.current = null
    }
  }, [topic])
}
