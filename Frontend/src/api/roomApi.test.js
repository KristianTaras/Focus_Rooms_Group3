import { afterEach, describe, expect, it, vi } from 'vitest'
import { createRoom, fetchSubjects } from './roomApi'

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

const soba = {
  hostId: 7,
  startTime: '2026-05-10T12:00:00',
  durationMinutes: 60,
  subjectId: 3,
  isPrivate: false,
}

describe('createRoom', () => {
  it('šalje sobu i vraća stvorenu sobu', async () => {
    const fetchMock = mockFetch({ status: 201, body: { id: 11 } })

    await expect(createRoom({ ...soba, inviteeIds: [2, 3] })).resolves.toEqual({ id: 11 })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/rooms')
    expect(options.method).toBe('POST')
    expect(JSON.parse(options.body)).toEqual({ ...soba, inviteeIds: [2, 3] })
  })

  it('bez pozvanih šalje prazan popis', async () => {
    const fetchMock = mockFetch({ status: 201, body: { id: 11 } })
    await createRoom(soba)
    expect(JSON.parse(fetchMock.mock.calls[0][1].body).inviteeIds).toEqual([])
  })

  it.each([
    [400, { error: 'You can only invite your friends' }, 'Možeš pozvati samo prijatelje'],
    [400, { error: 'Invited user not found' }, 'Pozvani korisnik više ne postoji'],
    [400, { startTime: 'must be in the future' }, 'Termin ne smije biti u prošlosti'],
    [400, { error: 'Subject not found' }, 'Odabrana tema više ne postoji, odaberi drugu'],
    [400, { durationMinutes: 'invalid' }, 'Trajanje mora biti od 15 do 240 minuta, u koracima od 15'],
    [400, { error: 'Nešto drugo' }, 'Trajanje mora biti od 15 do 240 minuta, u koracima od 15'],
    [400, {}, 'Provjeri unesene podatke'],
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch({ status, body })
    await expect(createRoom(soba)).rejects.toThrow(message)
  })

  it('kad odgovor nije JSON, koristi samo status', async () => {
    mockFetch({ status: 404 })
    await expect(createRoom(soba)).rejects.toThrow('Korisnik ne postoji, prijavi se ponovo')
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(createRoom(soba)).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})

describe('fetchSubjects', () => {
  it('vraća popis predmeta', async () => {
    mockFetch({ status: 200, body: [{ id: 1, name: 'Matematika' }] })
    await expect(fetchSubjects()).resolves.toEqual([{ id: 1, name: 'Matematika' }])
  })

  it('kad dohvat ne uspije vraća prazan popis', async () => {
    mockFetch({ status: 500, body: {} })
    await expect(fetchSubjects()).resolves.toEqual([])
  })

  it('kad server nije dostupan vraća prazan popis', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(fetchSubjects()).resolves.toEqual([])
  })
})
