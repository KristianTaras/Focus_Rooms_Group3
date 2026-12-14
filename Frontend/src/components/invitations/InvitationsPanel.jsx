import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { acceptInvitation, getInvitations, rejectInvitation } from '../../api/invitationsApi'
import {
  acceptStudyInvitation,
  getStudyInvitations,
  rejectStudyInvitation,
} from '../../api/studyInvitationsApi'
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

// Tekst obavijesti koja stiže kanalom obavijesti, ili null ako se ne odnosi na pozivnice
function notificationText({ type, invitation }) {
  if (type === 'ROOM_INVITATION_RECEIVED') return `${invitation.hostUsername} te poziva u sobu`
  if (type === 'STUDY_GROUP_INVITATION_RECEIVED') return `${invitation.senderUsername} te poziva na zajedničko učenje`
  if (type === 'STUDY_GROUP_INVITATION_ACCEPTED') return `${invitation.recipientUsername} je prihvatio tvoj poziv na učenje`
  return null
}

// Primljene pozivnice u bočnoj traci: pozivi na zajedničko učenje (G3FR-369) i pozivnice u sobe
// (G3FR-371). Na obje se odgovara s Prihvati / Odbij, a prihvaćene sobe imaju link.
function InvitationsPanel({ userId }) {
  const [invitations, setInvitations] = useState([])
  const [studyInvitations, setStudyInvitations] = useState([])
  const [notice, setNotice] = useState(null)
  const [error, setError] = useState(null)
  const [busyId, setBusyId] = useState(null)

  const reload = useCallback(async () => {
    try {
      const [rooms, study] = await Promise.all([getInvitations(userId), getStudyInvitations(userId)])
      setInvitations(rooms)
      setStudyInvitations(study)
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
    const text = notificationText(notification)
    if (!text) return
    setNotice(text)
    reload()
  }, [reload])

  useFriendNotifications(userId, handleNotification)

  // key razlikuje pozivnice u sobu i pozive na učenje koji imaju isti id
  async function respond(invitation, action, key = `room-${invitation.id}`) {
    setBusyId(key)
    setError(null)
    try {
      await action(userId, invitation.id)
      // Na pozivnicu je odgovoreno, pa obavijest "… te poziva" više nije potrebna
      setNotice(null)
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

      {studyInvitations.length > 0 && (
        <ul className="invitations" aria-label="Pozivi na učenje">
          {studyInvitations.map((invitation) => (
            <li key={`study-${invitation.id}`} className="invitation">
              <p className="invitation__title">
                <strong>{invitation.senderUsername}</strong> te poziva na zajedničko učenje
              </p>
              {invitation.message && <p className="invitation__message">„{invitation.message}”</p>}
              <span className="invitation__actions">
                <button type="button" onClick={() => respond(invitation, acceptStudyInvitation, `study-${invitation.id}`)}
                  disabled={busyId === `study-${invitation.id}`}>
                  Prihvati
                </button>
                <button type="button" className="invitation__reject"
                  onClick={() => respond(invitation, rejectStudyInvitation, `study-${invitation.id}`)}
                  disabled={busyId === `study-${invitation.id}`}>
                  Odbij
                </button>
              </span>
            </li>
          ))}
        </ul>
      )}

      {invitations.length === 0 && studyInvitations.length === 0 && (
        <p className="sidebar-section__empty">Nemaš pozivnica.</p>
      )}

      {invitations.length > 0 && (
        <ul className="invitations" aria-label="Pozivnice u sobe">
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
                    disabled={busyId === `room-${invitation.id}`}>
                    Prihvati
                  </button>
                  <button type="button" className="invitation__reject"
                    onClick={() => respond(invitation, rejectInvitation)} disabled={busyId === `room-${invitation.id}`}>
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
