// API za postavke profila: slika, vidljivost i promjena lozinke (G3FR-362)

async function readError(response, fallback) {
  const data = await response.json().catch(() => ({}))
  return new Error(fallback(response.status, data))
}

async function request(url, options, fallback) {
  let response
  try {
    response = await fetch(url, options)
  } catch {
    throw new Error('Server nije dostupan, pokušaj kasnije')
  }
  if (!response.ok) throw await readError(response, fallback)
  return response.status === 204 ? null : response.json()
}

function avatarError(status, data) {
  if (status === 413) return 'Slika smije imati najviše 8 MB'
  if (status === 400) {
    if (data.error === 'Image file is empty') return 'Odabrana datoteka je prazna'
    return 'Dopuštene su samo PNG, JPG, GIF i WEBP slike'
  }
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Slika nije spremljena, pokušaj ponovo'
}

function passwordError(status, data) {
  if (status === 400) {
    if (data.error === 'Current password is incorrect') return 'Trenutna lozinka nije točna'
    if (data.error === 'New password must be different from the current one') return 'Nova lozinka mora biti drugačija od trenutne'
    return 'Provjeri unesene podatke'
  }
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Lozinka nije promijenjena, pokušaj ponovo'
}

function visibilityError(status) {
  if (status === 404) return 'Korisnik ne postoji, prijavi se ponovo'
  if (status >= 500) return 'Server nije dostupan, pokušaj kasnije'
  return 'Postavka nije spremljena, pokušaj ponovo'
}

export function avatarUrl(userId, version) {
  return `/api/users/${userId}/avatar${version ? `?v=${version}` : ''}`
}

// Vraća null ako korisnik još nema sliku
export async function getAvatarInfo(userId) {
  let response
  try {
    response = await fetch(avatarUrl(userId), { method: 'HEAD' })
  } catch {
    return null
  }
  return response.ok ? avatarUrl(userId, Date.now()) : null
}

export function uploadAvatar(userId, file) {
  const form = new FormData()
  form.append('file', file)
  return request(avatarUrl(userId), { method: 'PUT', body: form }, avatarError)
}

export function deleteAvatar(userId) {
  return request(avatarUrl(userId), { method: 'DELETE' }, avatarError)
}

export function getVisibility(userId) {
  return request(`/api/users/${userId}/visibility`, {}, visibilityError)
}

export function setVisibility(userId, visibility) {
  return request(`/api/users/${userId}/visibility`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ visibility }),
  }, visibilityError)
}

export function changePassword(userId, { currentPassword, newPassword }) {
  return request(`/api/users/${userId}/password`, {
    method: 'PUT',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ currentPassword, newPassword }),
  }, passwordError)
}
