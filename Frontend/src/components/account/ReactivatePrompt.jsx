import { useState } from 'react'
import { reactivateAccount } from '../../api/accountApi'

// Prikazuje se na prijavi kad je račun deaktiviran: jedan klik ga vraća i prijavljuje korisnika
function ReactivatePrompt({ credentials, onReactivated }) {
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  async function handleClick() {
    setBusy(true)
    setError(null)
    try {
      const user = await reactivateAccount(credentials)
      onReactivated(user)
    } catch (e) {
      setError(e.message)
      setBusy(false)
    }
  }

  return (
    <div className="reactivate-prompt">
      <button type="button" onClick={handleClick} disabled={busy}>Reaktiviraj račun</button>
      {error && <p className="server-error" role="alert">{error}</p>}
    </div>
  )
}

export default ReactivatePrompt
