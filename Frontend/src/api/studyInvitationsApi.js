// API za pozive na zajedničko učenje / studijsku grupu (G3FR-369)

const MESSAGES = {
  'You cannot invite yourself': 'Ne možeš pozvati sebe',
  'Message is too long': 'Poruka je preduga (najviše 200 znakova)',
  "This user's profile is private": 'Ovaj profil je privatan',
  'This user is not available': 'Korisnik trenutno nije dostupan',
  'Invited user not found': 'Korisnik više ne postoji',
  'Invitation already sent': 'Poziv je već poslan',
  'Invitation is no longer pending': 'Na poziv je već odgovoreno',
  'Only the invited user can respond to this invitation': 'Na ovaj poziv ne možeš odgovoriti',
  'Invitation not found': 'Poziv više ne postoji',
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

export function sendStudyInvitation(userId, recipientId, message = null) {
  return request(`/api/users/${userId}/study-invitations`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ recipientId, message }),
  })
}

export function getStudyInvitations(userId) {
  return request(`/api/users/${userId}/study-invitations`)
}

export function acceptStudyInvitation(userId, invitationId) {
  return request(`/api/users/${userId}/study-invitations/${invitationId}/accept`, { method: 'POST' })
}

export function rejectStudyInvitation(userId, invitationId) {
  return request(`/api/users/${userId}/study-invitations/${invitationId}/reject`, { method: 'POST' })
}
