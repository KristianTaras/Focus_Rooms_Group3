import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { acceptInvitation, getInvitations, rejectInvitation } from '../../api/invitationsApi'
import { useFriendNotifications } from '../../hooks/useFriendNotifications'
import { formatDuration } from '../rooms/roomTime'
import './Invitations.css'

// "pet 20.12. u 18:30"
function formatStart(isoTime) {
  const date = new Date(isoTime)
  const day = date.toLocaleDateString('hr-HR', { weekday: 'short' })
  const dm = `${date.getDate()}.${date.getMonth() + 1}.`
  const time = date.toLocaleTimeString('hr-HR', { hour: '2-digit', minute: '2-digit' })
  return `${day} ${dm} u ${time}`
}

// Primljene pozivnice u bočnoj traci: Prihvati / Odbij, a prihvaćene imaju link na sobu (G3FR-371)
function InvitationsPanel({ userId }) {
  const [invitations, setInvitations] = useState([])
  const [notice, setNotice] = useState(null)
  const [error, setError] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const reload = useCallback(async () => {
    try {
      setInvitations(await getInvitations(userId))
      setError(null)
    } catch (e) {
      setError(e.message)
    }
  }, [userId])

  useEffect(() => {
    // eslint-disable-next-line react-hooks/set-state-in-effect -- prvo učitavanje sa servera
    reload()
  }, [reload])

  // Nove pozivnice stižu istim kanalom kao obavijesti o prijateljstvima
  const handleNotification = useCallback((notification) => {
    if (notification.type !== 'ROOM_INVITATION_RECEIVED') return
    setNotice(`${notification.invitation.hostUsername} te poziva u sobu`)
    reload()
  }, [reload])

  useFriendNotifications(userId, handleNotification)

  async function respond(invitation, action) {
    setBusyId(invitation.id)
    setError(null)
    try {
      await action(userId, invitation.id)
      await reload()
    } catch (e) {
      setError(e.message)
    } finally {
      setBusyId(null)
    }
  }

  return (
    <div className="invitations-panel">
      {notice && (
        <p className="invitations-panel__notice" role="status">
          {notice}
          <button type="button" className="invitations-panel__close" aria-label="Zatvori obavijest"
            onClick={() => setNotice(null)}>×</button>
        </p>
      )}

      {invitations.length === 0 ? (
        <p className="sidebar-section__empty">Nemaš pozivnica.</p>
      ) : (
        <ul className="invitations" aria-label="Pozivnice">
          {invitations.map((invitation) => (
            <li key={invitation.id} className="invitation">
              <p className="invitation__title">
                <strong>{invitation.hostUsername}</strong> te poziva
                {invitation.roomStatus === 'ACTIVE' && <span className="invitation__live"> · u tijeku</span>}
              </p>
              <p className="invitation__time">
                {formatStart(invitation.startTime)} · {formatDuration(invitation.durationMinutes)}
              </p>

              {invitation.status === 'PENDING' ? (
                <span className="invitation__actions">
                  <button type="button" onClick={() => respond(invitation, acceptInvitation)}
                    disabled={busyId === invitation.id}>
                    Prihvati
                  </button>
                  <button type="button" className="invitation__reject"
                    onClick={() => respond(invitation, rejectInvitation)} disabled={busyId === invitation.id}>
                    Odbij
                  </button>
                </span>
              ) : (
                <Link to={`/sobe/${invitation.roomId}`} className="invitation__link">Otvori sobu →</Link>
              )}
            </li>
          ))}
        </ul>
      )}

      {error && <p className="field-error" role="alert">{error}</p>}
    </div>
  )
}

export default InvitationsPanel
