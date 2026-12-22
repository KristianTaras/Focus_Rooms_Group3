import { afterEach, describe, expect, it, vi } from 'vitest'
import { deactivateAccount, deleteAccount, reactivateAccount } from './accountApi'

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

describe('deactivateAccount', () => {
  it('šalje lozinku na ispravnu adresu', async () => {
    const fetchMock = mockFetch({ status: 204 })

    await expect(deactivateAccount(7, 'Sunflower#482')).resolves.toBeNull()

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/account/deactivate')
    expect(options.method).toBe('POST')
    expect(JSON.parse(options.body)).toEqual({ password: 'Sunflower#482' })
  })
})

describe('deleteAccount', () => {
  it('šalje lozinku na ispravnu adresu', async () => {
    const fetchMock = mockFetch({ status: 200, body: { deleted: true } })

    await expect(deleteAccount(7, 'Sunflower#482')).resolves.toEqual({ deleted: true })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/account/delete')
  })

  it.each([
    [400, { error: 'Password is incorrect' }, 'Lozinka nije točna'],
    [400, {}, 'Unesi lozinku'],
    [401, {}, 'Pogrešan email ili lozinka'],
    [404, {}, 'Račun ne postoji'],
    [409, {}, 'Račun je već aktivan'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch({ status, body })
    await expect(deleteAccount(7, 'x')).rejects.toThrow(message)
  })

  it('kad odgovor nije JSON, koristi samo status', async () => {
    mockFetch({ status: 404 })
    await expect(deleteAccount(7, 'x')).rejects.toThrow('Račun ne postoji')
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(deleteAccount(7, 'x')).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})

describe('reactivateAccount', () => {
  it('šalje email i lozinku', async () => {
    const fetchMock = mockFetch({ status: 200, body: { id: 7 } })

    await expect(reactivateAccount({ email: 'ana@algebra.hr', password: 'Sunflower#482' }))
      .resolves.toEqual({ id: 7 })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/auth/reactivate')
    expect(JSON.parse(options.body)).toEqual({ email: 'ana@algebra.hr', password: 'Sunflower#482' })
  })
})
