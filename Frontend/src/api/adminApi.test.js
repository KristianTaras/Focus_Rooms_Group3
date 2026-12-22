import { afterEach, describe, expect, it, vi } from 'vitest'
import { getAdminRooms } from './adminApi'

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

describe('getAdminRooms', () => {
  it('bez filtra dohvaća sve sobe', async () => {
    const fetchMock = mockFetch({ status: 200, body: [{ id: 1 }] })

    await expect(getAdminRooms(7)).resolves.toEqual([{ id: 1 }])
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/admin/rooms')
  })

  it('s filtrom dodaje status u upit', async () => {
    const fetchMock = mockFetch({ status: 200, body: [] })

    await getAdminRooms(7, 'ACTIVE')
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/admin/rooms?status=ACTIVE')
  })

  it.each([
    [403, {}, 'Ovaj popis vidi samo administrator'],
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [400, { error: 'Unknown status' }, 'Unknown status'],
    [400, {}, 'Nepoznat status sobe'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch({ status, body })
    await expect(getAdminRooms(7)).rejects.toThrow(message)
  })

  it('kad odgovor nije JSON, koristi samo status', async () => {
    mockFetch({ status: 403 })
    await expect(getAdminRooms(7)).rejects.toThrow('Ovaj popis vidi samo administrator')
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(getAdminRooms(7)).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})
