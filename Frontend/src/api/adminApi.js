function errorMessage(status, data) {
  if (status === 403) return 'Ovaj popis vidi samo administrator'
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status === 400) return data.error || 'Nepoznat status sobe'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Nešto nije u redu, pokušaj ponovo'
}

export async function getAdminRooms(userId, status) {
  const query = status ? `?status=${status}` : ''
  let response
  try {
    response = await fetch(`/api/users/${userId}/admin/rooms${query}`)
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }

  if (response.ok) return response.json()

  const data = await response.json().catch(() => ({}))
  throw new Error(errorMessage(response.status, data))
}
