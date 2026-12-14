import { useEffect, useRef, useState } from 'react'
import './ConfirmDialog.css'

// Općeniti dijalog potvrde (npr. uklanjanje prijatelja). Escape ili "Odustani" zatvara bez promjene.
function ConfirmDialog({ title, message, confirmLabel, onConfirm, onCancel }) {
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState(null)
  const cancelRef = useRef(null)

  useEffect(() => {
    cancelRef.current?.focus()
    function handleKeyDown(event) {
      if (event.key === 'Escape' && !busy) onCancel()
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [busy, onCancel])

  async function handleConfirm() {
    setBusy(true)
    setError(null)
    try {
      await onConfirm()
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  return (
    <div className="confirm-dialog__backdrop">
      <div className="confirm-dialog card" role="dialog" aria-modal="true" aria-labelledby="confirm-dialog-title">
        <h2 id="confirm-dialog-title">{title}</h2>
        <p className="confirm-dialog__message">{message}</p>
        {error && <p className="field-error" role="alert">{error}</p>}
        <div className="confirm-dialog__actions">
          <button type="button" ref={cancelRef} className="confirm-dialog__cancel" onClick={onCancel} disabled={busy}>
            Odustani
          </button>
          <button type="button" className="confirm-dialog__confirm" onClick={handleConfirm} disabled={busy}>
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  )
}

export default ConfirmDialog
