import { afterEach, describe, expect, it, vi } from 'vitest'
import { RECOMMENDATION_BASES, getRecommendations } from './recommendationsApi'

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

describe('RECOMMENDATION_BASES', () => {
  it('nudi tri osnove za preporuku', () => {
    expect(RECOMMENDATION_BASES.map((b) => b.value)).toEqual(['subjects', 'program', 'friends'])
  })
})

describe('getRecommendations', () => {
  it('bez parametara koristi predmete i limit 5', async () => {
    const fetchMock = mockFetch(200, [])

    await getRecommendations(7)
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/recommendations?basis=subjects&limit=5')
  })

  it('šalje odabranu osnovu i limit', async () => {
    const fetchMock = mockFetch(200, [{ id: 9 }])

    await expect(getRecommendations(7, 'friends', 3)).resolves.toEqual([{ id: 9 }])
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/recommendations?basis=friends&limit=3')
  })

  it.each([
    [500, 'Server nije dostupan, pokušaj kasnije'],
    [404, 'Preporuke se ne mogu učitati'],
  ])('status %i daje razumljivu poruku', async (status, message) => {
    mockFetch(status, {})
    await expect(getRecommendations(7)).rejects.toThrow(message)
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(getRecommendations(7)).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})
