import './RoomBadges.css'

// Oznake sobe: tema iz kataloga predmeta i je li soba privatna ili javna
function RoomBadges({ subjectName, isPrivate }) {
  return (
    <p className="room-badges">
      <span className="room-badge room-badge--theme">{subjectName || 'Bez teme'}</span>
      <span className={`room-badge ${isPrivate ? 'room-badge--private' : 'room-badge--public'}`}>
        {isPrivate ? 'Privatna' : 'Javna'}
      </span>
    </p>
  )
}

export default RoomBadges
