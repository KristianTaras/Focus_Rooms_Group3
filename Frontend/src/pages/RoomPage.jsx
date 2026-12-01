import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../context/authContext'
import { useRoomPresence } from '../hooks/useRoomPresence'
import ParticipantList from '../components/rooms/ParticipantList'
import RoomCountdown from '../components/rooms/RoomCountdown'

// Poruke s backenda prevedene na hrvatski
const ERROR_MESSAGES = {
  'Room not found': 'Soba ne postoji.',
  'Room is not active': 'Soba trenutno nije aktivna.',
}

function RoomPage() {
  const { roomId } = useParams()
  const { user } = useAuth()
  const { participants, status, error, timing } = useRoomPresence(roomId, user.id)

  return (
    <>
      <h1 className="page-title">Soba #{roomId}</h1>

      <div className="card">
        {status === 'connecting' && <p>Spajanje na sobu…</p>}

        {status === 'error' && (
          <p className="server-error">{ERROR_MESSAGES[error] || error}</p>
        )}

        {status === 'closed' && <p className="notice">Soba je zatvorena.</p>}

        {status === 'joined' && timing && (
          <RoomCountdown startsAt={timing.startsAt} endsAt={timing.endsAt} />
        )}

        {status === 'joined' && (
          <ParticipantList participants={participants} currentUserId={user.id} />
        )}

        {status !== 'joined' && status !== 'connecting' && (
          <Link to="/">← Natrag na početnu</Link>
        )}
      </div>
    </>
  )
}

export default RoomPage
