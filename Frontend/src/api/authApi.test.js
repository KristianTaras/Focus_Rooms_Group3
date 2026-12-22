import { afterEach, describe, expect, it, vi } from 'vitest'
import { login, register, registerAndLogin } from './authApi'
import { ACCOUNT_DEACTIVATED_MESSAGE } from './accountApi'

afterEach(() => {
  vi.restoreAllMocks()
})

function mockFetch(responses) {
  const list = Array.isArray(responses) ? responses : [responses]
  const fetchMock = vi.fn()
  for (const r of list) {
    fetchMock.mockResolvedValueOnce({
      ok: r.status < 400,
      status: r.status,
      json: () => (r.body === undefined ? Promise.reject(new Error('nema tijela')) : Promise.resolve(r.body)),
    })
  }
  globalThis.fetch = fetchMock
  return fetchMock
}

describe('register', () => {
  it('šalje podatke i vraća korisnika', async () => {
    const fetchMock = mockFetch({ status: 200, body: { id: 7, username: 'ana_k' } })

    await expect(register({ username: 'ana_k', email: 'ana@algebra.hr', password: 'Sunflower#482' }))
      .resolves.toEqual({ id: 7, username: 'ana_k' })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/auth/register')
    expect(options.method).toBe('POST')
    expect(JSON.parse(options.body)).toEqual({
      username: 'ana_k',
      email: 'ana@algebra.hr',
      password: 'Sunflower#482',
    })
  })
})

describe('login', () => {
  it('šalje email i lozinku', async () => {
    const fetchMock = mockFetch({ status: 200, body: { id: 7 } })

    await expect(login({ email: 'ana@algebra.hr', password: 'Sunflower#482' })).resolves.toEqual({ id: 7 })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/auth/login')
  })

  it.each([
    [403, { error: 'Account is deactivated' }, ACCOUNT_DEACTIVATED_MESSAGE],
    [401, {}, 'Pogrešan email ili lozinka'],
    [409, { error: 'Email already exists' }, 'Taj email je već registriran'],
    [409, { error: 'Username already exists' }, 'To korisničko ime je zauzeto'],
    [409, {}, 'Korisnik već postoji'],
    [400, {}, 'Provjeri unesene podatke'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
    [403, { error: 'Something else' }, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch({ status, body })
    await expect(login({ email: 'ana@algebra.hr', password: 'x' })).rejects.toThrow(message)
  })

  it('kad odgovor nije JSON, koristi samo status', async () => {
    mockFetch({ status: 401 })
    await expect(login({ email: 'ana@algebra.hr', password: 'x' })).rejects.toThrow('Pogrešan email ili lozinka')
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(login({ email: 'ana@algebra.hr', password: 'x' }))
      .rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})

describe('registerAndLogin', () => {
  it('nakon registracije odmah prijavljuje korisnika', async () => {
    const fetchMock = mockFetch([
      { status: 200, body: { id: 7 } },
      { status: 200, body: { id: 7, username: 'ana_k' } },
    ])

    await expect(registerAndLogin({ username: 'ana_k', email: 'ana@algebra.hr', password: 'Sunflower#482' }))
      .resolves.toEqual({ id: 7, username: 'ana_k' })

    expect(fetchMock.mock.calls.map((c) => c[0])).toEqual(['/api/auth/register', '/api/auth/login'])
  })

  it('ako registracija ne uspije, ne prijavljuje', async () => {
    const fetchMock = mockFetch({ status: 409, body: { error: 'Email already exists' } })

    await expect(registerAndLogin({ username: 'ana_k', email: 'ana@algebra.hr', password: 'x' }))
      .rejects.toThrow('Taj email je već registriran')
    expect(fetchMock).toHaveBeenCalledTimes(1)
  })
})
