// API za status računa: deaktivacija, reaktivacija i brisanje (G3FR-363)

export const ACCOUNT_DEACTIVATED_MESSAGE = 'Račun je deaktiviran. Reaktiviraj ga da bi se prijavio.'

function errorMessage(status, data) {
  if (status === 400 && data.error === 'Password is incorrect') return 'Lozinka nije točna'
  if (status === 400) return 'Unesi lozinku'
  if (status === 401) return 'Pogrešan email ili lozinka'
  if (status === 404) return 'Račun ne postoji'
  if (status === 409) return 'Račun je već aktivan'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Nešto nije u redu, pokušaj ponovo'
}

async function postJson(url, body) {
  let response
  try {
    response = await fetch(url, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(body),
    })
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }
  if (response.ok) return response.status === 204 ? null : response.json()
  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}

export function deactivateAccount(userId, password) {
  return postJson(`/api/users/${userId}/account/deactivate`, { password })
}

export function deleteAccount(userId, password) {
  return postJson(`/api/users/${userId}/account/delete`, { password })
}

export function reactivateAccount({ email, password }) {
  return postJson('/api/auth/reactivate', { email, password })
}
