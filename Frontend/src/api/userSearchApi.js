// API za pretragu korisnika s filtrima i stranicama (G3FR-365)

// Gradi upit samo od popunjenih polja, npr. { q: 'ana', page: 0 } → "q=ana&page=0"
export function buildSearchQuery({ q, studyProgram, studyYear, subjectId, page = 0, size = 10 }) {
  const params = new URLSearchParams()
  const values = { q: q?.trim(), studyProgram, studyYear, subjectId, page, size }

  Object.entries(values).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      params.set(key, String(value))
    }
  })
  return params.toString()
}

function errorMessage(status) {
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status === 400) return 'Provjeri filtre pretrage'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Pretraga nije uspjela, pokušaj ponovo'
}

export async function searchUsers(userId, filters) {
  let response
  try {
    response = await fetch(`/api/users/${userId}/search?${buildSearchQuery(filters)}`)
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }
  if (!response.ok) throw new Error(errorMessage(response.status))
  return response.json()
}
