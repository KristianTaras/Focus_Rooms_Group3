// Povijest održanih soba i zapis sobe (G3FR-376)

function errorMessage(status, data) {
  if (status === 403) return 'Ovaj zapis mogu vidjeti samo sudionici sobe'
  if (status === 404 && data.error === 'Room not found') return 'Soba ne postoji'
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status === 400) return 'Datum "od" ne smije biti nakon datuma "do"'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Nešto nije u redu, pokušaj ponovo'
}

async function request(url) {
  let response
  try {
    response = await fetch(url)
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }
  if (response.ok) return response.json()
  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}

// Šalje samo popunjene filtre, npr. { from: '2026-12-01', page: 0 } → "from=2026-12-01&page=0&size=10"
export function buildHistoryQuery({ from, to, subjectId, page = 0, size = 10 }) {
  const params = new URLSearchParams()
  Object.entries({ from, to, subjectId, page, size }).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') params.set(key, String(value))
  })
  return params.toString()
}

export function getRoomHistory(userId, filters) {
  return request(`/api/users/${userId}/rooms?${buildHistoryQuery(filters)}`)
}

export function getRoomRecord(userId, roomId) {
  return request(`/api/users/${userId}/rooms/${roomId}/record`)
}
