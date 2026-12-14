// API za prijateljstva i zahtjeve za prijateljstvo (G3FR-364)

const MESSAGES = {
  'You cannot send a friend request to yourself': 'Ne možeš sebi poslati zahtjev',
  'Friend request already sent': 'Zahtjev je već poslan',
  'This user has already sent you a friend request': 'Ovaj korisnik ti je već poslao zahtjev',
  'You are already friends': 'Već ste prijatelji',
  'Friend request is no longer pending': 'Na zahtjev je već odgovoreno',
  'Friend request not found': 'Zahtjev više ne postoji',
  'Only the recipient can respond to this friend request': 'Na ovaj zahtjev ne možeš odgovoriti',
  'You are not friends': 'Više niste prijatelji',
  'You cannot remove yourself': 'Ne možeš ukloniti sebe',
}

function errorMessage(status, data) {
  if (data.error && MESSAGES[data.error]) return MESSAGES[data.error]
  if (status === 404) return 'Korisnik ne postoji'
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
  if (response.ok) return response.status === 204 ? null : response.json()
  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}

export function sendFriendRequest(userId, addresseeId) {
  return request(`/api/users/${userId}/friend-requests`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ addresseeId }),
  })
}

export function getReceivedRequests(userId) {
  return request(`/api/users/${userId}/friend-requests/received`)
}

export function acceptFriendRequest(userId, requestId) {
  return request(`/api/users/${userId}/friend-requests/${requestId}/accept`, { method: 'POST' })
}

export function rejectFriendRequest(userId, requestId) {
  return request(`/api/users/${userId}/friend-requests/${requestId}/reject`, { method: 'POST' })
}

export function getFriends(userId) {
  return request(`/api/users/${userId}/friends`)
}

export function getRelation(userId, otherUserId) {
  return request(`/api/users/${userId}/friends/${otherUserId}/relation`)
}

// Uklanja prijateljstvo kod oba korisnika (G3FR-366)
export function removeFriend(userId, friendId) {
  return request(`/api/users/${userId}/friends/${friendId}`, { method: 'DELETE' })
}
