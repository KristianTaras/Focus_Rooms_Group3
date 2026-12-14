import { useCallback, useEffect, useState } from 'react'
import {
  acceptFriendRequest, getFriends, getReceivedRequests, rejectFriendRequest, removeFriend,
} from '../../api/friendsApi'
import { useFriendNotifications } from '../../hooks/useFriendNotifications'
import FriendRequestList from './FriendRequestList'
import FriendList from './FriendList'
import ConfirmDialog from '../ui/ConfirmDialog'
import './Friends.css'

function notificationText(notification) {
  const { type, request } = notification
  if (type === 'FRIEND_REQUEST_RECEIVED') return `${request.requesterUsername} ti je poslao zahtjev za prijateljstvo`
  if (type === 'FRIEND_REQUEST_ACCEPTED') return `${request.addresseeUsername} je prihvatio tvoj zahtjev`
  return null
}

// Prijatelji, primljeni zahtjevi i obavijesti u bočnoj traci
function FriendsPanel({ userId }) {
  const [friends, setFriends] = useState([])
  const [requests, setRequests] = useState([])
  const [notice, setNotice] = useState(null)
  const [error, setError] = useState(null)
  const [busyId, setBusyId] = useState(null)
  const [toRemove, setToRemove] = useState(null)

  const reload = useCallback(async () => {
    try {
      const [friendList, received] = await Promise.all([getFriends(userId), getReceivedRequests(userId)])
      setFriends(friendList)
      setRequests(received)
      setError(null)
    } catch (e) {
      setError(e.message)
    }
  }, [userId])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- prvo učitavanje s servera
    reload()
  }, [reload])

  const handleNotification = useCallback((notification) => {
    // Design pattern: Observer - Tino (G3FR-366). Panel je pretplatnik (observer) na kanal obavijesti:
    // kad drugi korisnik ukloni prijateljstvo, samo osvježi popis, bez obavijesti
    if (notification.type === 'FRIEND_REMOVED') {
      reload()
      return
    }
    const text = notificationText(notification)
    // Istim kanalom stižu i pozivnice u sobe (G3FR-371) – njih prikazuje InvitationsPanel
    if (!text) return
    setNotice(text)
    reload()
  }, [reload])

  useFriendNotifications(userId, handleNotification)

  async function respond(request, action) {
    setBusyId(request.id)
    setError(null)
    try {
      await action(userId, request.id)
      await reload()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusyId(null)
    }
  }

  async function handleRemove() {
    await removeFriend(userId, toRemove.userId)
    setToRemove(null)
    await reload()
  }

  return (
    <div className="friends-panel">
      {notice && (
        <p className="friends-panel__notice" role="status">
          {notice}
          <button type="button" className="friends-panel__close" aria-label="Zatvori obavijest"
            onClick={() => setNotice(null)}>×</button>
        </p>
      )}
      {requests.length > 0 && (
        <h4 className="friends-panel__subtitle">
          Zahtjevi <span className="friends-panel__badge">{requests.length}</span>
        </h4>
      )}
      <FriendRequestList requests={requests} busyId={busyId}
        onAccept={(r) => respond(r, acceptFriendRequest)}
        onReject={(r) => respond(r, rejectFriendRequest)} />
      <FriendList friends={friends} onRemove={setToRemove} />
      {toRemove && (
        <ConfirmDialog
          title="Ukloniti prijatelja?"
          message={`${toRemove.username} više neće biti na tvom popisu prijatelja, a ni ti na njegovom.`}
          confirmLabel="Ukloni"
          onConfirm={handleRemove}
          onCancel={() => setToRemove(null)}
        />
      )}
      {error && <p className="field-error" role="alert">{error}</p>}
    </div>
  )
}

export default FriendsPanel
