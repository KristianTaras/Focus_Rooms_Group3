import { Link } from 'react-router-dom'
import RoomBadges from '../rooms/RoomBadges'
import { formatDuration } from '../rooms/roomTime'
import { formatRoomStart } from './historyFormat'

// Popis održanih soba; svaka kartica vodi na zapis sobe
function RoomHistoryList({ rooms }) {
  return (
    <ul className="history-list">
      {rooms.map((room) => (
        <li key={room.roomId}>
          <Link to={`/povijest/${room.roomId}`} className="history-card">
            <div className="history-card__main">
              <p className="history-card__date">{formatRoomStart(room.startTime)}</p>
              <p className="history-card__meta">
                {formatDuration(room.durationMinutes)} · domaćin {room.hostUsername} ·{' '}
                sudionika: {room.participantCount} · poruka: {room.messageCount}
              </p>
            </div>
            <RoomBadges subjectName={room.subjectName} isPrivate={room.isPrivate} />
            <span className="history-card__arrow" aria-hidden="true">→</span>
          </Link>
        </li>
      ))}
    </ul>
  )
}

export default RoomHistoryList
