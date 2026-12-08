function errorMessage(status, data) {
  if (status === 400) {
    if (data.error === 'You can only invite your friends') return 'Možeš pozvati samo prijatelje'
    if (data.error === 'Invited user not found') return 'Pozvani korisnik više ne postoji'
    if (data.startTime) return 'Termin ne smije biti u prošlosti'
    if (data.error === 'Subject not found') return 'Odabrana tema više ne postoji, odaberi drugu'
    if (data.durationMinutes || data.error) return 'Trajanje mora biti od 15 do 240 minuta, u koracima od 15'
    return 'Provjeri unesene podatke'
  }
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Nešto nije u redu, pokušaj ponovo'
}

export async function createRoom({ hostId, startTime, durationMinutes, subjectId, isPrivate, inviteeIds = [] }) {
  let response
  try {
    response = await fetch('/api/rooms', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ hostId, startTime, durationMinutes, subjectId, isPrivate, inviteeIds }),
    })
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }

  if (response.ok) return response.json()

  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}

// Katalog predmeta za odabir teme sobe; ako dohvat ne uspije, forma radi i bez teme
export async function fetchSubjects() {
  try {
    const response = await fetch('/api/subjects')
    return response.ok ? response.json() : []
  } catch {
    return []
  }
}
