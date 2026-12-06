import { useEffect, useState } from 'react'
import { getRelation, sendFriendRequest } from '../../api/friendsApi'

const LABELS = {
  REQUEST_SENT: 'Zahtjev poslan',
  REQUEST_RECEIVED: 'Čeka tvoj odgovor',
  FRIENDS: 'Prijatelji',
}

// Gumb "Dodaj prijatelja"; ako veza već postoji, prikazuje njezino stanje
function AddFriendButton({ userId, otherUserId }) {
  const [relation, setRelation] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let active = true
    getRelation(userId, otherUserId)
      .then((data) => { if (active) setRelation(data.relation) })
      .catch(() => { if (active) setRelation('NONE') })
    return () => { active = false }
  }, [userId, otherUserId])

  async function handleClick() {
    setBusy(true)
    setError(null)
    try {
      await sendFriendRequest(userId, otherUserId)
      setRelation('REQUEST_SENT')
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  if (relation === null) return null

  if (relation !== 'NONE') {
    return <span className="add-friend__state">{LABELS[relation]}</span>
  }

  return (
    <span className="add-friend">
      <button type="button" className="add-friend__button" onClick={handleClick} disabled={busy}>
        Dodaj prijatelja
      </button>
      {error && <span className="field-error" role="alert">{error}</span>}
    </span>
  )
}

export default AddFriendButton
