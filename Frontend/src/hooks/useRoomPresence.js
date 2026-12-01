import { useEffect, useState } from 'react'
import { createRoomClient } from '../api/roomSocket'

// Spaja se na sobu preko WebSocketa i prati tko je trenutno u njoj.
// status: 'connecting' | 'joined' | 'closed' | 'error'
export function useRoomPresence(roomId, userId) {
  const [participants, setParticipants] = useState([])
  const [status, setStatus] = useState('connecting')
  const [error, setError] = useState(null)

  useEffect(() => {
    const client = createRoomClient(userId)

    client.onConnect = () => {
      // Popis sudionika – backend ga šalje svima kad netko uđe ili izađe
      client.subscribe(`/topic/rooms/${roomId}`, (frame) => {
        const message = JSON.parse(frame.body)

        if (message.type === 'PRESENCE') {
          setParticipants(message.participants)
          setStatus('joined')
        }

        if (message.type === 'ROOM_CLOSED') {
          setStatus('closed')
          client.deactivate()
        }
      })

      // Greške koje backend šalje samo ovom korisniku
      client.subscribe(`/topic/users/${userId}/errors`, (frame) => {
        const message = JSON.parse(frame.body)
                setError(message.error)
        setStatus('error')
        client.deactivate()
      })

      // Tek nakon pretplata javljamo da ulazimo u sobu
      client.publish({ destination: `/app/rooms/${roomId}/join` })
    }

    client.onStompError = (frame) => {
      setError(frame.headers.message || 'Spajanje nije uspjelo')
      setStatus('error')
      client.deactivate()
    }

    client.activate()

    // Kad korisnik napusti stranicu: javi izlazak i zatvori vezu
    return () => {
      if (client.connected) {
        client.publish({ destination: `/app/rooms/${roomId}/leave` })
      }
      client.deactivate()
    }
  }, [roomId, userId])

  return { participants, status, error }
}
