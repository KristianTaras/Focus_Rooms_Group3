import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  avatarUrl,
  changePassword,
  deleteAvatar,
  getAvatarInfo,
  getVisibility,
  setVisibility,
  uploadAvatar,
} from './settingsApi'

afterEach(() => {
  vi.restoreAllMocks()
})

function mockFetch({ status, body }) {
  const fetchMock = vi.fn().mockResolvedValue({
    ok: status < 400,
    status,
    json: () => (body === undefined ? Promise.reject(new Error('nema tijela')) : Promise.resolve(body)),
  })
  globalThis.fetch = fetchMock
  return fetchMock
}

describe('avatarUrl', () => {
  it('bez verzije vraća osnovnu putanju', () => {
    expect(avatarUrl(7)).toBe('/api/users/7/avatar')
  })

  it('s verzijom dodaje parametar za izbjegavanje cachea', () => {
    expect(avatarUrl(7, 123)).toBe('/api/users/7/avatar?v=123')
  })
})

describe('getAvatarInfo', () => {
  it('vraća putanju sa svježom verzijom kad slika postoji', async () => {
    const fetchMock = mockFetch({ status: 200, body: {} })
    const url = await getAvatarInfo(7)

    expect(fetchMock.mock.calls[0][1]).toEqual({ method: 'HEAD' })
    expect(url).toMatch(/^\/api\/users\/7\/avatar\?v=\d+$/)
  })

  it('vraća null kad slike nema', async () => {
    mockFetch({ status: 404, body: {} })
    await expect(getAvatarInfo(7)).resolves.toBeNull()
  })

  it('vraća null kad poziv padne', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(getAvatarInfo(7)).resolves.toBeNull()
  })
})

describe('uploadAvatar', () => {
  it('šalje datoteku kao FormData', async () => {
    const fetchMock = mockFetch({ status: 200, body: { ok: true } })
    const file = new File(['abc'], 'slika.png', { type: 'image/png' })

    await expect(uploadAvatar(7, file)).resolves.toEqual({ ok: true })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/avatar')
    expect(options.method).toBe('PUT')
    expect(options.body).toBeInstanceOf(FormData)
    expect(options.body.get('file')).toBe(file)
  })

  it.each([
    [413, {}, 'Slika smije imati najviše 8 MB'],
    [400, { error: 'Image file is empty' }, 'Odabrana datoteka je prazna'],
    [400, {}, 'Dopuštene su samo PNG, JPG, GIF i WEBP slike'],
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Slika nije spremljena, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch({ status, body })
    await expect(uploadAvatar(7, new File([''], 'a.png'))).rejects.toThrow(message)
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(uploadAvatar(7, new File([''], 'a.png')))
      .rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})

describe('deleteAvatar', () => {
  it('na 204 vraća null', async () => {
    const fetchMock = mockFetch({ status: 204 })
    await expect(deleteAvatar(7)).resolves.toBeNull()
    expect(fetchMock.mock.calls[0][1].method).toBe('DELETE')
  })
})

describe('vidljivost profila', () => {
  it('dohvaća trenutnu postavku', async () => {
    const fetchMock = mockFetch({ status: 200, body: { visibility: 'PUBLIC' } })
    await expect(getVisibility(7)).resolves.toEqual({ visibility: 'PUBLIC' })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/visibility')
  })

  it('sprema novu postavku', async () => {
    const fetchMock = mockFetch({ status: 200, body: { visibility: 'FRIENDS' } })
    await expect(setVisibility(7, 'FRIENDS')).resolves.toEqual({ visibility: 'FRIENDS' })

    const [, options] = fetchMock.mock.calls[0]
    expect(options.method).toBe('PUT')
    expect(JSON.parse(options.body)).toEqual({ visibility: 'FRIENDS' })
  })

  it.each([
    [404, 'Korisnik ne postoji, prijavi se ponovo'],
    [500, 'Server nije dostupan, pokušaj kasnije'],
    [400, 'Postavka nije spremljena, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, message) => {
    mockFetch({ status, body: {} })
    await expect(setVisibility(7, 'PUBLIC')).rejects.toThrow(message)
  })
})

describe('changePassword', () => {
  it('šalje staru i novu lozinku', async () => {
    const fetchMock = mockFetch({ status: 204 })
    await expect(changePassword(7, { currentPassword: 'Sunflower#482', newPassword: 'Maple!Leaf93' }))
      .resolves.toBeNull()

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/password')
    expect(JSON.parse(options.body)).toEqual({
      currentPassword: 'Sunflower#482',
      newPassword: 'Maple!Leaf93',
    })
  })

  it.each([
    [400, { error: 'Current password is incorrect' }, 'Trenutna lozinka nije točna'],
    [400, { error: 'New password must be different from the current one' }, 'Nova lozinka mora biti drugačija od trenutne'],
    [400, {}, 'Provjeri unesene podatke'],
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Lozinka nije promijenjena, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch({ status, body })
    await expect(changePassword(7, { currentPassword: 'a', newPassword: 'b' })).rejects.toThrow(message)
  })
})
