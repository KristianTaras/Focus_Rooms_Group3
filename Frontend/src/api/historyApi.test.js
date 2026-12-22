import { afterEach, describe, expect, it, vi } from 'vitest'
import { buildHistoryQuery, getRoomHistory, getRoomRecord } from './historyApi'

describe('buildHistoryQuery', () => {
  it('šalje samo popunjene filtre', () => {
    expect(buildHistoryQuery({ from: '', to: '', subjectId: '' })).toBe('page=0&size=10')
  })

  it('šalje datume, temu i stranicu', () => {
    expect(buildHistoryQuery({ from: '2026-12-01', to: '2026-12-31', subjectId: '6', page: 2 }))
      .toBe('from=2026-12-01&to=2026-12-31&subjectId=6&page=2&size=10')
  })
})

describe('getRoomHistory i getRoomRecord', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  function mockFetch(status, body) {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: status < 400,
      status,
      json: () => (body === undefined ? Promise.reject(new Error('nema tijela')) : Promise.resolve(body)),
    })
    globalThis.fetch = fetchMock
    return fetchMock
  }

  it('dohvaća povijest s filtrima u upitu', async () => {
    const fetchMock = mockFetch(200, { content: [] })

    await expect(getRoomHistory(7, { from: '2026-12-01' })).resolves.toEqual({ content: [] })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/rooms?from=2026-12-01&page=0&size=10')
  })

  it('dohvaća zapis jedne sobe', async () => {
    const fetchMock = mockFetch(200, { roomId: 11 })

    await expect(getRoomRecord(7, 11)).resolves.toEqual({ roomId: 11 })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/rooms/11/record')
  })

  it.each([
    [403, {}, 'Ovaj zapis mogu vidjeti samo sudionici sobe'],
    [404, { error: 'Room not found' }, 'Soba ne postoji'],
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [400, {}, 'Datum "od" ne smije biti nakon datuma "do"'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch(status, body)
    await expect(getRoomRecord(7, 11)).rejects.toThrow(message)
  })

  it('kad odgovor nije JSON, koristi samo status', async () => {
    mockFetch(403, undefined)
    await expect(getRoomRecord(7, 11)).rejects.toThrow('Ovaj zapis mogu vidjeti samo sudionici sobe')
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(getRoomHistory(7, {})).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})
