import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import { useAuth } from '../context/authContext'
import { getRoomRecord } from '../api/historyApi'
import { noteDownloadUrl } from '../api/noteApi'
import ShareNote from '../components/history/ShareNote'
import RoomBadges from '../components/rooms/RoomBadges'
import { formatDuration } from '../components/rooms/roomTime'
import { formatClock, formatRoomStart } from '../components/history/historyFormat'
import '../components/history/History.css'

// Zapis sobe (G3FR-376): podaci o sobi, sudionici i transkript chata. Vidljivo samo sudionicima.
function RoomRecordPage() {
  const { roomId } = useParams()
  const { user } = useAuth()
  const [record, setRecord] = useState(null)
  const [error, setError] = useState(null)
  const [sharing, setSharing] = useState(false)

  useEffect(() => {
    let active = true
    getRoomRecord(user.id, roomId)
      .then((result) => { if (active) setRecord(result) })
      .catch((e) => { if (active) setError(e.message) })
    return () => { active = false }
  }, [user.id, roomId])

  return (
    <>
      <h1 className="page-title">Zapis sobe #{roomId}</h1>

      <div className="card">
        {error && <p className="server-error" role="alert">{error}</p>}
        {!error && !record && <p>Učitavam…</p>}

        {record && (
          <>
            <div className="record-info">
              <p>
                <strong>{formatRoomStart(record.startTime)}</strong> – {formatClock(record.endsAt)}{' '}
                ({formatDuration(record.durationMinutes)}) · domaćin {record.hostUsername}
              </p>
              <RoomBadges subjectName={record.subjectName} isPrivate={record.isPrivate} />
            </div>

            <div className="record-actions">
              <a href={noteDownloadUrl(user.id, roomId, 'txt')}>Preuzmi .txt</a>
              <a href={noteDownloadUrl(user.id, roomId, 'pdf')}>Preuzmi .pdf</a>
              <button type="button" onClick={() => setSharing((open) => !open)}>
                {sharing ? 'Odustani' : 'Podijeli'}
              </button>
            </div>

            {sharing && (
              <ShareNote
                userId={user.id}
                roomId={roomId}
                participants={record.participants.filter((person) => person.userId !== user.id)}
              />
            )}

            <h2 className="record-section-title">Sudionici ({record.participants.length})</h2>
            <ul className="record-participants">
              {record.participants.map((person) => (
                <li key={person.userId}>
                  {person.username}
                  {person.userId === user.id && ' (ti)'}
                </li>
              ))}
            </ul>

            <h2 className="record-section-title">Transkript</h2>
            {record.transcript.length === 0 ? (
              <p className="history-empty">U ovoj sobi nije bilo poruka.</p>
            ) : (
              <ol className="transcript" aria-label="Transkript">
                {record.transcript.map((line) => (
                  <li key={line.id} className="transcript-line">
                    <span className="transcript-line__time">{formatClock(line.sentAt)}</span>
                    <p className="transcript-line__text">
                      <strong>{line.senderUsername}:</strong> {line.content}
                    </p>
                  </li>
                ))}
              </ol>
            )}
          </>
        )}

        <Link to="/povijest" className="record-back">← Natrag na povijest</Link>
      </div>
    </>
  )
}

export default RoomRecordPage
