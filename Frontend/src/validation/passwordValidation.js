export const MIN_PASSWORD = 8
export const MAX_PASSWORD = 20

export function validatePasswordChange({ currentPassword, newPassword, confirmPassword }) {
  const errors = {}

  if (!currentPassword) errors.currentPassword = 'Unesi trenutnu lozinku'

  if (!newPassword) {
    errors.newPassword = 'Unesi novu lozinku'
  } else if (newPassword.length < MIN_PASSWORD || newPassword.length > MAX_PASSWORD) {
    errors.newPassword = `Lozinka mora imati od ${MIN_PASSWORD} do ${MAX_PASSWORD} znakova`
  } else if (newPassword === currentPassword) {
    errors.newPassword = 'Nova lozinka mora biti drugačija od trenutne'
  }

  if (confirmPassword !== newPassword) errors.confirmPassword = 'Lozinke se ne podudaraju'

  return errors
}
