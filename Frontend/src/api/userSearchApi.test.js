import { afterEach, describe, expect, it, vi } from 'vitest'
import { buildSearchQuery, searchUsers } from './userSearchApi'

describe('buildSearchQuery', () => {
  it('šalje samo popunjene filtre', () => {
    expect(buildSearchQuery({ q: 'ana', studyProgram: '', studyYear: '', subjectId: '' }))
      .toBe('q=ana&page=0&size=10')
  })

  it('miče razmake s početka i kraja teksta', () => {
    expect(buildSearchQuery({ q: '  ana  ' })).toBe('q=ana&page=0&size=10')
  })

  it('preskače tekst koji je samo razmak', () => {
    expect(buildSearchQuery({ q: '   ', studyYear: '2' })).toBe('studyYear=2&page=0&size=10')
  })

  it('šalje sve filtre i stranicu', () => {
    const query = buildSearchQuery({
      q: 'ana', studyProgram: 'Programsko inženjerstvo', studyYear: '3', subjectId: '6', page: 2, size: 5,
    })
    const params = new URLSearchParams(query)

    expect(params.get('studyProgram')).toBe('Programsko inženjerstvo')
    expect(params.get('studyYear')).toBe('3')
    expect(params.get('subjectId')).toBe('6')
    expect(params.get('page')).toBe('2')
    expect(params.get('size')).toBe('5')
  })
})

describe('searchUsers', () => {
  afterEach(() => {
    vi.restoreAllMocks()
  })

  function mockFetch(status, body) {
    const fetchMock = vi.fn().mockResolvedValue({
      ok: status < 400,
      status,
      json: () => Promise.resolve(body),
    })
    globalThis.fetch = fetchMock
    return fetchMock
  }

  it('dohvaća rezultate s filtrima u upitu', async () => {
    const fetchMock = mockFetch(200, { content: [], totalPages: 0 })

    await expect(searchUsers(7, { q: 'ana' })).resolves.toEqual({ content: [], totalPages: 0 })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/search?q=ana&page=0&size=10')
  })

  it.each([
    [404, 'Korisnik ne postoji, prijavi se ponovo'],
    [400, 'Provjeri filtre pretrage'],
    [500, 'Server nije dostupan, pokušaj kasnije'],
    [418, 'Pretraga nije uspjela, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, message) => {
    mockFetch(status, {})
    await expect(searchUsers(7, {})).rejects.toThrow(message)
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(searchUsers(7, {})).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})
