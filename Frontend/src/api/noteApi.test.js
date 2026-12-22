import { afterEach, describe, expect, it, vi } from 'vitest'
import { getSharedNotes, noteDownloadUrl, shareNote } from './noteApi'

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

describe('noteDownloadUrl', () => {
  it('slaže adresu za preuzimanje u traženom formatu', () => {
    expect(noteDownloadUrl(7, 11, 'pdf')).toBe('/api/users/7/rooms/11/note?format=pdf')
    expect(noteDownloadUrl(7, 11, 'txt')).toBe('/api/users/7/rooms/11/note?format=txt')
  })
})

describe('shareNote', () => {
  it('šalje primatelje i format', async () => {
    const fetchMock = mockFetch({ status: 200, body: { shared: 2 } })

    await expect(shareNote(7, 11, [2, 3], 'pdf')).resolves.toEqual({ shared: 2 })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/rooms/11/note/share')
    expect(options.method).toBe('POST')
    expect(JSON.parse(options.body)).toEqual({ recipientIds: [2, 3], format: 'pdf' })
  })

  it.each([
    [403, {}, 'Bilješke mogu preuzeti samo sudionici sobe'],
    [404, { error: 'Room not found' }, 'Soba ne postoji'],
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [400, { error: 'Note can be shared only with room participants' }, 'Bilješke možeš podijeliti samo sa sudionicima sobe'],
    [400, {}, 'Provjeri odabrane članove i format'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch({ status, body })
    await expect(shareNote(7, 11, [2], 'txt')).rejects.toThrow(message)
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(shareNote(7, 11, [2], 'txt')).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})

describe('getSharedNotes', () => {
  it('dohvaća podijeljene bilješke', async () => {
    const fetchMock = mockFetch({ status: 200, body: [{ id: 1 }] })

    await expect(getSharedNotes(7)).resolves.toEqual([{ id: 1 }])
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/shared-notes')
  })

  it('javlja grešku kad dohvat ne uspije', async () => {
    mockFetch({ status: 404, body: {} })
    await expect(getSharedNotes(7)).rejects.toThrow('Korisnik ne postoji, prijavi se ponovo')
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(getSharedNotes(7)).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})
