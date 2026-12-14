// onRemove(friend) otvara dijalog potvrde u FriendsPanelu (G3FR-366)
function FriendList({ friends, onRemove }) {
  if (friends.length === 0) {
    return <p className="sidebar-section__empty">Još nemaš prijatelja. Pronađi ih na stranici „Pronađi ljude” ili u sobi za učenje.</p>
  }

  return (
    <ul className="friend-list">
      {friends.map((friend) => (
        <li key={friend.userId} className="friend-list__item">
          <span className="friend-list__avatar">{friend.username.slice(0, 2).toUpperCase()}</span>
          <span className="friend-list__name">{friend.username}</span>
          {onRemove && (
            <button type="button" className="friend-list__remove" onClick={() => onRemove(friend)}
              aria-label={`Ukloni ${friend.username} iz prijatelja`} title="Ukloni prijatelja">
              ×
            </button>
          )}
        </li>
      ))}
    </ul>
  )
}

export default FriendList
