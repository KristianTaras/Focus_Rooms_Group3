import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '../../context/authContext'
import { deactivateAccount, deleteAccount } from '../../api/accountApi'
import ConfirmPasswordDialog from './ConfirmPasswordDialog'

const ACTIONS = {
  deactivate: {
    title: 'Deaktivirati račun?',
    description: 'Profil će biti skriven, a prijatelji te neće vidjeti. Sve ostaje spremljeno i račun možeš ponovno aktivirati prijavom.',
    confirmLabel: 'Deaktiviraj',
    run: deactivateAccount,
    doneTitle: 'Račun je deaktiviran',
    doneText: 'Odjavit ćemo te. Kad se poželiš vratiti, prijavi se i reaktiviraj račun.',
  },
  delete: {
    title: 'Trajno izbrisati račun?',
    description: 'Brišu se profil, slika, prijateljstva i komentari ocjena. Sobe i poruke ostaju, ali bez tvog imena. Ovo se ne može poništiti.',
    confirmLabel: 'Izbriši račun',
    danger: true,
    run: deleteAccount,
    doneTitle: 'Račun je izbrisan',
    doneText: 'Hvala što si učio s nama. Sada ćeš biti odjavljen.',
  },
}

// Deaktivacija i brisanje računa uz potvrdu lozinkom, poruka i odjava nakon toga
function AccountSection({ userId }) {
  const { logout } = useAuth()
  const navigate = useNavigate()
  const [pending, setPending] = useState(null)
  const [done, setDone] = useState(null)

  async function handleConfirm(password) {
    const action = ACTIONS[pending]
    await action.run(userId, password)
    setPending(null)
    setDone(action)
  }

  function handleFinish() {
    logout()
    navigate('/login', { replace: true })
  }

  return (
    <section className="settings-section">
      <h2>Račun</h2>
      <p className="settings-hint">Deaktivacija je privremena, a brisanje trajno.</p>
      <div className="account-section__actions">
        <button type="button" className="account-section__deactivate" onClick={() => setPending('deactivate')}>
          Deaktiviraj račun
        </button>
        <button type="button" className="button-danger" onClick={() => setPending('delete')}>
          Izbriši račun
        </button>
      </div>

      {pending && (
        <ConfirmPasswordDialog open {...ACTIONS[pending]} onConfirm={handleConfirm} onCancel={() => setPending(null)} />
      )}

      {done && (
        <div className="account-dialog__backdrop">
          <div className="account-dialog card" role="alertdialog" aria-modal="true" aria-labelledby="account-done-title">
            <h2 id="account-done-title">{done.doneTitle}</h2>
            <p className="account-dialog__text">{done.doneText}</p>
            <div className="account-dialog__actions">
              <button type="button" onClick={handleFinish} autoFocus>U redu</button>
            </div>
          </div>
        </div>
      )}
    </section>
  )
}

export default AccountSection
