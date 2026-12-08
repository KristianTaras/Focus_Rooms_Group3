import { useEffect, useState } from 'react'
import { getVisibility, setVisibility } from '../../api/settingsApi'

// Prekidač: javni profil (vidljiv drugima) ili privatni
function VisibilityToggle({ userId }) {
  const [visibility, setValue] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let active = true
    getVisibility(userId)
      .then((data) => { if (active) setValue(data.visibility) })
      .catch((e) => { if (active) setError(e.message) })
    return () => { active = false }
  }, [userId])

  async function handleToggle(event) {
    const next = event.target.checked ? 'PUBLIC' : 'PRIVATE'
    const previous = visibility
    setValue(next)
    setBusy(true)
    setError(null)
    try {
      await setVisibility(userId, next)
    } catch (e) {
      setValue(previous)
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  const isPublic = visibility === 'PUBLIC'

  return (
    <section className="settings-section">
      <h2>Vidljivost profila</h2>
      <label className="switch">
        <input type="checkbox" role="switch" checked={isPublic} onChange={handleToggle}
          disabled={visibility === null || busy} aria-checked={isPublic} />
        <span className="switch__track" aria-hidden="true" />
        <span>{isPublic ? 'Javni profil' : 'Privatni profil'}</span>
      </label>
      <p className="settings-hint">
        {isPublic
          ? 'Drugi korisnici te mogu pronaći i vidjeti tvoje podatke.'
          : 'Tvoj profil mogu pronaći samo tvoji prijatelji.'}
      </p>
      {error && <p className="field-error" role="alert">{error}</p>}
    </section>
  )
}

export default VisibilityToggle
