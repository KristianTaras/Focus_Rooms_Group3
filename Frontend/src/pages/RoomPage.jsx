import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../context/authContext'
import { useRoomPresence } from '../hooks/useRoomPresence'
import ParticipantList from '../components/rooms/ParticipantList'
import RoomCountdown from '../components/rooms/RoomCountdown'
import RoomChat from '../components/rooms/RoomChat'
import RoomSummary from '../components/rooms/RoomSummary'
import RatingModal from '../components/rooms/RatingModal'
import './RoomPage.css'

// Poruke s backenda prevedene na hrvatski
const ERROR_MESSAGES = {
  'Room not found': 'Soba ne postoji.',
  'Room is not active': 'Soba trenutno nije aktivna.',
  'Room is private': 'Soba je privatna. Ulaze samo domaćin i njegovi prijatelji.',
}

function RoomPage() {
  const { roomId } = useParams()
  const { user } = useAuth()
  const {
    participants,
    status,
    error,
    timing,
    messages,
    chatError,
    sendMessage,
    attendees,
    closedAt,
  } = useRoomPresence(roomId, user.id)
  const [ratingOpen, setRatingOpen] = useState(true)

  if (status === 'closed') {
    return (
      <>
        <h1 className="page-title">Soba #{roomId}</h1>
        <RoomSummary
          roomId={roomId}
          timing={timing}
          closedAt={closedAt}
          attendees={attendees}
          messageCount={messages.length}
          currentUserId={user.id}
        />

        {/* Skočni prozor za ocjenu (G3FR-299) iznad sažetka */}
        <RatingModal open={ratingOpen} onSkip={() => setRatingOpen(false)} />
      </>
    )
  }

  if (status !== 'joined') {
    return (
      <>
        <h1 className="page-title">Soba #{roomId}</h1>

        <div className="card">
          {status === 'connecting' && <p>Spajanje na sobu…</p>}

          {status === 'error' && (
            <p className="server-error">{ERROR_MESSAGES[error] || error}</p>
          )}

          {status !== 'connecting' && <Link to="/">← Natrag na početnu</Link>}
        </div>
      </>
    )
  }

  return (
    <>
      <h1 className="page-title">Soba #{roomId}</h1>

      {timing && (
        <div className="card">
          <RoomCountdown startsAt={timing.startsAt} endsAt={timing.endsAt} />
        </div>
      )}

      <div className="room-grid">
        <div className="card">
          <RoomChat
            messages={messages}
            currentUserId={user.id}
            onSend={sendMessage}
            error={chatError}
          />
        </div>

        <div className="card">
          <ParticipantList participants={participants} currentUserId={user.id} />
        </div>
      </div>
    </>
  )
}

export default RoomPage
