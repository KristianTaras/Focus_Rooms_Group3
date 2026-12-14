import { useEffect, useState } from 'react'
import { getRecommendations, RECOMMENDATION_BASES } from '../../api/recommendationsApi'
import { sendStudyInvitation } from '../../api/studyInvitationsApi'
import ConfirmDialog from '../ui/ConfirmDialog'
import './Recommendations.css'

function displayName(person) {
  return person.firstName ? `${person.firstName} ${person.lastName}` : person.username
}

function initials(person) {
  if (person.firstName) return `${person.firstName[0]}${person.lastName[0]}`.toUpperCase()
  return person.username.slice(0, 2).toUpperCase()
}

// "Ljudi koje možda poznaješ" u bočnoj traci: kartice preporuka s gumbom "Pozovi" (G3FR-369)
function RecommendationsPanel({ userId }) {
  const [basis, setBasis] = useState('subjects')
  const [people, setPeople] = useState(null)
  const [error, setError] = useState(null)
  const [invitedIds, setInvitedIds] = useState([])
  const [confirming, setConfirming] = useState(null)

  useEffect(() => {
    let active = true
    getRecommendations(userId, basis)
      .then((list) => {
        if (!active) return
        setPeople(list)
        setError(null)
      })
      .catch((e) => { if (active) setError(e.message) })
    return () => { active = false }
  }, [userId, basis])

  async function invite() {
    await sendStudyInvitation(userId, confirming.userId)
    setInvitedIds((ids) => [...ids, confirming.userId])
    setConfirming(null)
  }

  return (
    <div className="recommendations">
      <select className="recommendations__basis" value={basis} aria-label="Preporuči po"
        onChange={(event) => setBasis(event.target.value)}>
        {RECOMMENDATION_BASES.map((option) => (
          <option key={option.value} value={option.value}>{option.label}</option>
        ))}
      </select>

      {error && <p className="field-error" role="alert">{error}</p>}

      {!error && people?.length === 0 && (
        <p className="sidebar-section__empty">
          Nema preporuka. Ispuni studij i predmete na profilu ili dodaj prijatelje.
        </p>
      )}

      {people?.length > 0 && (
        <ul className="recommendations__list" aria-label="Preporuke">
          {people.map((person) => {
            const invited = invitedIds.includes(person.userId)
            return (
              <li key={person.userId} className="recommendation-card">
                <span className="recommendation-card__avatar">{initials(person)}</span>
                <div className="recommendation-card__info">
                  <p className="recommendation-card__name">{displayName(person)}</p>
                  <p className="recommendation-card__reason">{person.reason}</p>
                </div>
                {invited ? (
                  <span className="recommendation-card__sent">Poslano ✓</span>
                ) : (
                  <button type="button" className="recommendation-card__invite" onClick={() => setConfirming(person)}>
                    Pozovi
                  </button>
                )}
              </li>
            )
          })}
        </ul>
      )}

      {confirming && (
        <ConfirmDialog
          title="Poziv na zajedničko učenje"
          message={`Pozvati ${displayName(confirming)} da učite zajedno? Dobit će obavijest i moći prihvatiti ili odbiti poziv.`}
          confirmLabel="Pozovi"
          tone="primary"
          onConfirm={invite}
          onCancel={() => setConfirming(null)}
        />
      )}
    </div>
  )
}

export default RecommendationsPanel
