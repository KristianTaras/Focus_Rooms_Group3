import { useEffect, useRef, useState } from 'react'
import './Account.css'

// Dijalog potvrde: radnja se izvršava tek nakon unosa lozinke
function ConfirmPasswordDialog({ open, title, description, confirmLabel, danger, onConfirm, onCancel }) {
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)
  const inputRef = useRef(null)

  useEffect(() => {
    if (!open) return undefined
    inputRef.current?.focus()
    function handleKeyDown(event) {
      if (event.key === 'Escape' && !busy) onCancel()
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [open, busy, onCancel])

  if (!open) return null

  async function handleSubmit(event) {
    event.preventDefault()
    if (!password) {
      setError('Unesi lozinku')
      return
    }
    setBusy(true)
    setError(null)
    try {
      await onConfirm(password)
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  return (
    <div className="account-dialog__backdrop">
      <form className="account-dialog card" role="dialog" aria-modal="true"
        aria-labelledby="account-dialog-title" onSubmit={handleSubmit} noValidate>
        <h2 id="account-dialog-title">{title}</h2>
        <p className="account-dialog__text">{description}</p>
        <div className="form-field">
          <label htmlFor="confirm-password">Lozinka</label>
          <input id="confirm-password" ref={inputRef} type="password" value={password}
            onChange={(e) => setPassword(e.target.value)} aria-invalid={Boolean(error)} />
          {error && <span className="field-error" role="alert">{error}</span>}
        </div>
        <div className="account-dialog__actions">
          <button type="button" className="account-dialog__cancel" onClick={onCancel} disabled={busy}>
            Odustani
          </button>
          <button type="submit" className={danger ? 'button-danger' : undefined} disabled={busy}>
            {confirmLabel}
          </button>
        </div>
      </form>
    </div>
  )
}

export default ConfirmPasswordDialog
