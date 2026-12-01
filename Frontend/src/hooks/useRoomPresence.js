import { useEffect, useRef, useState } from 'react'
import { createRoomClient } from '../api/roomSocket'

// Backend šalje vrijeme kao ISO tekst ili kao broj sekundi – pretvaramo u milisekunde
function toMs(value) {
  return typeof value === 'number' ? value * 1000 : Date.parse(value)
}

// Poruka iz chata s vremenom pretvorenim u milisekunde
function toChatMessage(message) {
  return { ...message, sentAt: toMs(message.sentAt) }
}

// Spaja se na sobu preko WebSocketa: prati tko je u sobi, vrijeme sobe i chat.
// status: 'connecting' | 'joined' | 'closed' | 'error'
export function useRoomPresence(roomId, userId) {
  const [participants, setParticipants] = useState([])
  const [status, setStatus] = useState('connecting')
  const [error, setError] = useState(null)
  const [timing, setTiming] = useState(null)
  const [messages, setMessages] = useState([])
  const [chatError, setChatError] = useState(null)
  const [attendees, setAttendees] = useState([])
  const [closedAt, setClosedAt] = useState(null)
  const clientRef = useRef(null)

  useEffect(() => {
    const client = createRoomClient(userId)
    clientRef.current = client
    // Dok nismo u sobi, svaka greška znači da ulazak nije uspio.
    // Kad smo već u sobi, greške se odnose na chat (npr. prazna poruka).
    let joined = false

    client.onConnect = () => {
      joined = false

      // Sudionici, nove poruke i zatvaranje sobe – stižu svima u sobi
      client.subscribe(`/topic/rooms/${roomId}`, (frame) => {
        const message = JSON.parse(frame.body)

        if (message.type === 'PRESENCE') {
          joined = true
          setParticipants(message.participants)
          setStatus('joined')
          // Pamtimo svakoga tko je bio u sobi, i kad izađe – za sažetak na kraju
          setAttendees((current) => {
            const byId = new Map(current.map((p) => [p.userId, p]))
            message.participants.forEach((p) => byId.set(p.userId, p))
            return [...byId.values()]
          })
        }

        if (message.type === 'CHAT') {
          const chatMessage = toChatMessage(message)
          setMessages((current) =>
            current.some((m) => m.id === chatMessage.id) ? current : [...current, chatMessage],
          )
        }

        if (message.type === 'ROOM_CLOSED') {
          setClosedAt(toMs(message.at))
          setStatus('closed')
          client.deactivate()
        }
      })

      // Poruke samo za nas: stanje sobe i povijest chata
      client.subscribe(`/topic/users/${userId}/rooms/${roomId}`, (frame) => {
        const message = JSON.parse(frame.body)

        if (message.type === 'ROOM_STATE') {
          // Sat na računalu može kasniti ili žuriti, pa računamo razliku prema serveru
          const offset = toMs(message.serverTime) - Date.now()
          setTiming({
            startsAt: toMs(message.startTime) - offset,
            endsAt: toMs(message.endsAt) - offset,
          })
          // ROOM_STATE stiže tek nakon ulaska, pa tek sad smijemo tražiti povijest chata
          client.publish({ destination: `/app/rooms/${roomId}/history` })
        }

        if (message.type === 'CHAT_HISTORY') {
          setMessages(message.messages.map(toChatMessage))
        }
      })

      // Greške koje backend šalje samo ovom korisniku
      client.subscribe(`/topic/users/${userId}/errors`, (frame) => {
        const message = JSON.parse(frame.body)

        if (joined) {
          setChatError(message.error)
          return
        }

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
      clientRef.current = null
    }
  }, [roomId, userId])

  // Šalje poruku u chat; vraća false ako veza trenutno ne radi
  function sendMessage(content) {
    const client = clientRef.current
    if (!client || !client.connected) {
      setChatError('Veza je prekinuta, pokušaj ponovno za par sekundi.')
      return false
    }

    setChatError(null)
    client.publish({
      destination: `/app/rooms/${roomId}/messages`,
      headers: { 'content-type': 'application/json' },
      body: JSON.stringify({ content }),
    })
    return true
  }

  return {
    participants,
    status,
    error,
    timing,
    messages,
    chatError,
    sendMessage,
    attendees,
    closedAt,
  }
}
