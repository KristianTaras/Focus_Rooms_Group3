import { useEffect, useRef } from 'react'
import { createRoomClient } from '../api/roomSocket'

// Sluša obavijesti o prijateljstvima za prijavljenog korisnika (WebSocket)
export function useFriendNotifications(userId, onNotification) {
  const handlerRef = useRef(onNotification)

  useEffect(() => {
    handlerRef.current = onNotification
  }, [onNotification])

  useEffect(() => {
    if (!userId) return undefined
    const client = createRoomClient(userId)
    client.onConnect = () => {
      client.subscribe(`/topic/users/${userId}/notifications`, (frame) => {
        try {
          handlerRef.current?.(JSON.parse(frame.body))
        } catch {
          // neispravna poruka se preskače
        }
      })
    }
    client.activate()
    return () => {
      client.deactivate()
    }
  }, [userId])
}
