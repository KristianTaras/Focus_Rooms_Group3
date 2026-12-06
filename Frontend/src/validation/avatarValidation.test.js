import { describe, expect, it } from 'vitest'
import { MAX_IMAGE_BYTES, validateAvatarFile } from './avatarValidation'

function fakeFile(type, size) {
  return { type, size }
}

describe('validateAvatarFile', () => {
  it('prihvaća PNG, JPG, GIF i WEBP', () => {
    for (const type of ['image/png', 'image/jpeg', 'image/gif', 'image/webp']) {
      expect(validateAvatarFile(fakeFile(type, 1000))).toBeNull()
    }
  })

  it('odbija druge vrste datoteka', () => {
    expect(validateAvatarFile(fakeFile('application/pdf', 1000))).toBe('Dopuštene su samo PNG, JPG, GIF i WEBP slike')
    expect(validateAvatarFile(fakeFile('image/svg+xml', 1000))).not.toBeNull()
  })

  it('odbija sliku veću od 8 MB, a prihvaća točno 8 MB', () => {
    expect(validateAvatarFile(fakeFile('image/png', MAX_IMAGE_BYTES))).toBeNull()
    expect(validateAvatarFile(fakeFile('image/png', MAX_IMAGE_BYTES + 1))).toBe('Slika smije imati najviše 8 MB')
  })

  it('odbija praznu ili neodabranu datoteku', () => {
    expect(validateAvatarFile(fakeFile('image/png', 0))).toBe('Odabrana datoteka je prazna')
    expect(validateAvatarFile(null)).toBe('Odaberi sliku')
  })
})
