import { Link } from 'react-router-dom'
import { formatDuration } from './roomTime'
import './RoomSummary.css'

// 24-satno vrijeme, npr. "20:15"
function formatTime(ms) {
  return new Date(ms).toLocaleTimeString('hr-HR', { hour: '2-digit', minute: '2-digit' })
}

// Ekran koji se prikaže kad backend zatvori sobu
function RoomSummary({ roomId, timing, closedAt, attendees, messageCount, currentUserId }) {
  const others = attendees.filter((person) => person.userId !== currentUserId)
  const minutes = timing ? Math.round((timing.endsAt - timing.startsAt) / 60000) : null

  return (
    <div className="card room-summary">
      <p className="room-summary__icon" aria-hidden="true">
        ✓
      </p>
      <h2 className="room-summary__title">Soba je završila</h2>
      <p className="room-summary__subtitle">Bravo, odradili ste sesiju učenja!</p>

      <dl className="room-summary__stats">
        {minutes !== null && (
          <div>
            <dt>Trajanje</dt>
            <dd>{formatDuration(minutes)}</dd>
          </div>
        )}
        {closedAt && (
          <div>
            <dt>Završeno u</dt>
            <dd>{formatTime(closedAt)}</dd>
          </div>
        )}
        <div>
          <dt>Poruka u chatu</dt>
          <dd>{messageCount}</dd>
        </div>
      </dl>

      <p className="room-summary__people">
        {others.length > 0
          ? `Učio/la si s: ${others.map((person) => person.username).join(', ')}`
          : 'Ovaj put si učio/la sam/a.'}
      </p>

      <div className="room-summary__actions">
        {roomId && (
          <Link to={`/povijest/${roomId}`} className="button-link button-link--secondary">
            Pogledaj zapis
          </Link>
        )}
        <Link to="/" className="button-link">
          Natrag na početnu
        </Link>
        <Link to="/sobe/nova" className="button-link button-link--secondary">
          Zakaži novu sobu
        </Link>
      </div>
    </div>
  )
}

export default RoomSummary
