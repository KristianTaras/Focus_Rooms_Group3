import { useState } from 'react'
import FormField from '../auth/FormField'
import { useAuthForm } from '../auth/useAuthForm'
import { changePassword } from '../../api/settingsApi'
import { validatePasswordChange } from '../../validation/passwordValidation'

const EMPTY = { currentPassword: '', newPassword: '', confirmPassword: '' }

function PasswordForm({ userId }) {
  const [saved, setSaved] = useState(false)

  const { values, errors, serverError, submitting, handleChange, handleSubmit } =
    useAuthForm(EMPTY, validatePasswordChange, (v) => changePassword(userId, v), () => setSaved(true))

  function handleFieldChange(event) {
    setSaved(false)
    handleChange(event)
  }

  return (
    <section className="settings-section">
      <h2>Promjena lozinke</h2>
      <form className="auth-form settings-form" onSubmit={handleSubmit} noValidate>
        <FormField label="Trenutna lozinka" name="currentPassword" type="password"
          value={values.currentPassword} error={errors.currentPassword} onChange={handleFieldChange} />
        <FormField label="Nova lozinka (8–20 znakova)" name="newPassword" type="password"
          value={values.newPassword} error={errors.newPassword} onChange={handleFieldChange} />
        <FormField label="Ponovi novu lozinku" name="confirmPassword" type="password"
          value={values.confirmPassword} error={errors.confirmPassword} onChange={handleFieldChange} />
        {serverError && <p className="server-error" role="alert">{serverError}</p>}
        <button type="submit" disabled={submitting}>Promijeni lozinku</button>
        {saved && <p className="notice">Lozinka promijenjena</p>}
      </form>
    </section>
  )
}

export default PasswordForm
