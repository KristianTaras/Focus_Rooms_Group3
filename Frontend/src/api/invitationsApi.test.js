import { afterEach, describe, expect, it, vi } from 'vitest'
import { acceptInvitation, getInvitations, rejectInvitation } from './invitationsApi'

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

describe('getInvitations', () => {
  it('dohvaća pozivnice', async () => {
    const fetchMock = mockFetch(200, [{ id: 1 }])
    await expect(getInvitations(7)).resolves.toEqual([{ id: 1 }])
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/invitations')
  })
})

describe('odgovor na pozivnicu', () => {
  it('prihvaća pozivnicu', async () => {
    const fetchMock = mockFetch(200, { status: 'ACCEPTED' })
    await expect(acceptInvitation(7, 5)).resolves.toEqual({ status: 'ACCEPTED' })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/invitations/5/accept')
    expect(options.method).toBe('POST')
  })

  it('odbija pozivnicu', async () => {
    const fetchMock = mockFetch(200, { status: 'REJECTED' })
    await rejectInvitation(7, 5)
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/invitations/5/reject')
  })

  it.each([
    [400, { error: 'Invitation is no longer pending' }, 'Na pozivnicu je već odgovoreno'],
    [400, { error: 'Room is already closed' }, 'Soba je već završila'],
    [403, { error: 'Only the invited user can respond to this invitation' }, 'Na ovu pozivnicu ne možeš odgovoriti'],
    [404, { error: 'Invitation not found' }, 'Pozivnica više ne postoji'],
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
    [400, { error: 'Nepoznata greška' }, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch(status, body)
    await expect(acceptInvitation(7, 5)).rejects.toThrow(message)
  })

  it('kad odgovor nije JSON, koristi samo status', async () => {
    mockFetch(404, undefined)
    await expect(acceptInvitation(7, 5)).rejects.toThrow('Korisnik ne postoji, prijavi se ponovo')
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(getInvitations(7)).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})
