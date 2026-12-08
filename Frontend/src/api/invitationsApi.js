// API za pozivnice u sobe (G3FR-371)

const MESSAGES = {
  'Invitation is no longer pending': 'Na pozivnicu je već odgovoreno',
  'Room is already closed': 'Soba je već završila',
  'Only the invited user can respond to this invitation': 'Na ovu pozivnicu ne možeš odgovoriti',
  'Invitation not found': 'Pozivnica više ne postoji',
}

function errorMessage(status, data) {
  if (data.error && MESSAGES[data.error]) return MESSAGES[data.error]
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Nešto nije u redu, pokušaj ponovo'
}

async function request(url, options = {}) {
  let response
  try {
    response = await fetch(url, options)
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }
  if (response.ok) return response.json()
  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}

export function getInvitations(userId) {
  return request(`/api/users/${userId}/invitations`)
}

export function acceptInvitation(userId, invitationId) {
  return request(`/api/users/${userId}/invitations/${invitationId}/accept`, { method: 'POST' })
}

export function rejectInvitation(userId, invitationId) {
  return request(`/api/users/${userId}/invitations/${invitationId}/reject`, { method: 'POST' })
}
