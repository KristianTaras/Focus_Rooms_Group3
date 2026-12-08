import AddFriendButton from '../friends/AddFriendButton'

function displayName(user) {
  return user.firstName ? `${user.firstName} ${user.lastName}` : user.username
}

function initials(user) {
  if (user.firstName) return `${user.firstName[0]}${user.lastName[0]}`.toUpperCase()
  return user.username.slice(0, 2).toUpperCase()
}

function details(user) {
  if (!user.studyProgram) return 'Profil još nije ispunjen'
  return `${user.studyProgram} · ${user.studyYear}. godina`
}

// Popis pronađenih korisnika s gumbom za dodavanje prijatelja
function UserSearchResults({ results, currentUserId }) {
  return (
    <ul className="search-results">
      {results.map((user) => (
        <li key={user.userId} className="search-result">
          <span className="search-result__avatar">{initials(user)}</span>
          <div className="search-result__info">
            <p className="search-result__name">{displayName(user)}</p>
            <p className="search-result__meta">@{user.username} · {details(user)}</p>
          </div>
          <AddFriendButton userId={currentUserId} otherUserId={user.userId} />
        </li>
      ))}
    </ul>
  )
}

export default UserSearchResults
