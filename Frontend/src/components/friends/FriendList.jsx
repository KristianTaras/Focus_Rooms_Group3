function FriendList({ friends }) {
  if (friends.length === 0) {
    return <p className="sidebar-section__empty">Još nemaš prijatelja. Dodaj ih iz sobe za učenje.</p>
  }

  return (
    <ul className="friend-list">
      {friends.map((friend) => (
        <li key={friend.userId} className="friend-list__item">
          <span className="friend-list__avatar">{friend.username.slice(0, 2).toUpperCase()}</span>
          {friend.username}
        </li>
      ))}
    </ul>
  )
}

export default FriendList
