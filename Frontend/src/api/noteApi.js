function errorMessage(status, data) {
  if (status === 403) return 'Bilješke mogu preuzeti samo sudionici sobe'
  if (status === 404 && data.error === 'Room not found') return 'Soba ne postoji'
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status === 400 && data.error === 'Note can be shared only with room participants') {
    return 'Bilješke možeš podijeliti samo sa sudionicima sobe'
  }
  if (status === 400) return 'Provjeri odabrane članove i format'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Nešto nije u redu, pokušaj ponovo'
}

export function noteDownloadUrl(userId, roomId, format) {
  return `/api/users/${userId}/rooms/${roomId}/note?format=${format}`
}

export async function shareNote(userId, roomId, recipientIds, format) {
  let response
  try {
    response = await fetch(`/api/users/${userId}/rooms/${roomId}/note/share`, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ recipientIds, format }),
    })
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }

  if (response.ok) return response.json()

  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}

export async function getSharedNotes(userId) {
  let response
  try {
    response = await fetch(`/api/users/${userId}/shared-notes`)
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }

  if (response.ok) return response.json()

  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}
