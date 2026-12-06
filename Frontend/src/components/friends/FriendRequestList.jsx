// Primljeni zahtjevi za prijateljstvo s gumbima Prihvati / Odbij
function FriendRequestList({ requests, onAccept, onReject, busyId }) {
  if (requests.length === 0) return null

  return (
    <ul className="friend-requests" aria-label="Zahtjevi za prijateljstvo">
      {requests.map((request) => (
        <li key={request.id} className="friend-request">
          <span className="friend-request__name">{request.requesterUsername}</span>
          <span className="friend-request__actions">
            <button type="button" onClick={() => onAccept(request)} disabled={busyId === request.id}>
              Prihvati
            </button>
            <button type="button" className="friend-request__reject" onClick={() => onReject(request)}
              disabled={busyId === request.id}>
              Odbij
            </button>
          </span>
        </li>
      ))}
    </ul>
  )
}

export default FriendRequestList
