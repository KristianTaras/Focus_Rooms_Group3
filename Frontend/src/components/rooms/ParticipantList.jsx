import AddFriendButton from '../friends/AddFriendButton'
import './ParticipantList.css'

function initials(name) {
  return name.slice(0, 2).toUpperCase()
}

// Prikaz sudionika koji su trenutno u sobi
function ParticipantList({ participants, currentUserId }) {
  return (
    <section className="participants">
      <h2 className="participants__title">
        Prisutni <span className="participants__count">{participants.length}</span>
      </h2>

      {participants.length === 0 ? (
        <p className="participants__empty">Još nitko nije u sobi.</p>
      ) : (
        <ul className="participants__list">
          {participants.map((participant) => {
            const isMe = participant.userId === currentUserId

            return (
              <li key={participant.userId} className="participant">
                <span className="participant__avatar">{initials(participant.username)}</span>
                <span className="participant__name">
                  {participant.username}
                  {isMe && <span className="participant__me"> (ti)</span>}
                </span>
                {!isMe && currentUserId && (
                  <AddFriendButton userId={currentUserId} otherUserId={participant.userId} />
                )}
                <span className="status-dot status-dot--online" title="U sobi" />
              </li>
            )
          })}
        </ul>
      )}
    </section>
  )
}

export default ParticipantList
