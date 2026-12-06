// Ista ograničenja kao na backendu (kao Discord avatar): PNG, JPG, GIF, WEBP do 8 MB
export const ALLOWED_IMAGE_TYPES = ['image/png', 'image/jpeg', 'image/gif', 'image/webp']
export const MAX_IMAGE_BYTES = 8 * 1024 * 1024

// Vraća poruku greške ili null ako je datoteka u redu
export function validateAvatarFile(file) {
  if (!file) return 'Odaberi sliku'
  if (file.size === 0) return 'Odabrana datoteka je prazna'
  if (!ALLOWED_IMAGE_TYPES.includes(file.type)) return 'Dopuštene su samo PNG, JPG, GIF i WEBP slike'
  if (file.size > MAX_IMAGE_BYTES) return 'Slika smije imati najviše 8 MB'
  return null
}
