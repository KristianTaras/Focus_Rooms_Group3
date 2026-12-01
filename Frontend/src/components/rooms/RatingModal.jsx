import { useEffect, useRef } from 'react'
import './RatingModal.css'

// Skočni prozor koji se otvori kad se soba zatvori. Korisnik ga može preskočiti
// gumbom ili tipkom Escape. Forma za ocjenu (G3FR-302) ide unutra kao children.
function RatingModal({ open, onSkip, children }) {
  const skipButtonRef = useRef(null)

  useEffect(() => {
    if (!open) return

    skipButtonRef.current?.focus()

    function handleKeyDown(event) {
      if (event.key === 'Escape') onSkip()
    }
    window.addEventListener('keydown', handleKeyDown)
    return () => window.removeEventListener('keydown', handleKeyDown)
  }, [open, onSkip])

  if (!open) return null

  return (
    <div className="rating-modal__backdrop">
      <div className="rating-modal card" role="dialog" aria-modal="true" aria-labelledby="rating-modal-title">
        <h2 id="rating-modal-title" className="rating-modal__title">Soba je završila</h2>
        <p className="rating-modal__text">Kako ti je bilo? Ocijeni sobu i pomozi drugima.</p>

        {children}

        <button type="button" className="link-button rating-modal__skip" ref={skipButtonRef} onClick={onSkip}>
          Preskoči
        </button>
      </div>
    </div>
  )
}

export default RatingModal
