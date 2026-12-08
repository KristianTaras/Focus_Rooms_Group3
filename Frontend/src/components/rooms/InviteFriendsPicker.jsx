import { useEffect, useState } from 'react'
import { getFriends } from '../../api/friendsApi'

// Odabir prijatelja koje se poziva u sobu (G3FR-371); javlja popis odabranih id-eva
function InviteFriendsPicker({ userId, selectedIds, onChange }) {
  const [friends, setFriends] = useState(null)
  const [error, setError] = useState(null)

  useEffect(() => {
    let active = true
    getFriends(userId)
      .then((list) => { if (active) setFriends(list) })
      .catch((e) => { if (active) setError(e.message) })
    return () => { active = false }
  }, [userId])

  function toggle(friendId) {
    onChange(selectedIds.includes(friendId)
      ? selectedIds.filter((id) => id !== friendId)
      : [...selectedIds, friendId])
  }

  return (
    <fieldset className="invite-picker">
      <legend>Pozovi prijatelje</legend>

      {error && <span className="field-error">{error}</span>}
      {!error && friends === null && <span className="room-form__hint">Učitavam prijatelje…</span>}
      {friends?.length === 0 && (
        <span className="room-form__hint">Još nemaš prijatelja koje možeš pozvati.</span>
      )}

      {friends?.length > 0 && (
        <ul className="invite-picker__list">
          {friends.map((friend) => (
            <li key={friend.userId}>
              <label className="invite-picker__option">
                <input type="checkbox" checked={selectedIds.includes(friend.userId)}
                  onChange={() => toggle(friend.userId)} />
                {friend.username}
              </label>
            </li>
          ))}
        </ul>
      )}
    </fieldset>
  )
}

export default InviteFriendsPicker
