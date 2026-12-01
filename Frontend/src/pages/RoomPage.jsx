import { useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../context/authContext'
import { useRoomPresence } from '../hooks/useRoomPresence'
import ParticipantList from '../components/rooms/ParticipantList'
import RoomCountdown from '../components/rooms/RoomCountdown'
import RoomChat from '../components/rooms/RoomChat'
import RatingModal from '../components/rooms/RatingModal'
import './RoomPage.css'

// Poruke s backenda prevedene na hrvatski
const ERROR_MESSAGES = {
  'Room not found': 'Soba ne postoji.',
  'Room is not active': 'Soba trenutno nije aktivna.',
}

function RoomPage() {
  const { roomId } = useParams()
  const { user } = useAuth()
  const { participants, status, error, timing, messages, chatError, sendMessage } =
    useRoomPresence(roomId, user.id)
  const [ratingOpen, setRatingOpen] = useState(true)

  if (status !== 'joined') {
    return (
      <>
        <h1 className="page-title">Soba #{roomId}</h1>

        <div className="card">
          {status === 'connecting' && <p>Spajanje na sobu…</p>}

          {status === 'error' && (
            <p className="server-error">{ERROR_MESSAGES[error] || error}</p>
          )}

          {status === 'closed' && <p className="notice">Soba je zatvorena.</p>}

          {status !== 'connecting' && <Link to="/">← Natrag na početnu</Link>}
        </div>

        <RatingModal open={status === 'closed' && ratingOpen} onSkip={() => setRatingOpen(false)} />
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
