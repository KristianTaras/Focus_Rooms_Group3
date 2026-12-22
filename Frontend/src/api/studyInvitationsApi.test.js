import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  acceptStudyInvitation,
  getStudyInvitations,
  rejectStudyInvitation,
  sendStudyInvitation,
} from './studyInvitationsApi'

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

describe('sendStudyInvitation', () => {
  it('bez poruke šalje null', async () => {
    const fetchMock = mockFetch(201, { id: 3 })

    await expect(sendStudyInvitation(7, 9)).resolves.toEqual({ id: 3 })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/study-invitations')
    expect(JSON.parse(options.body)).toEqual({ recipientId: 9, message: null })
  })

  it('šalje poruku kad je upisana', async () => {
    const fetchMock = mockFetch(201, { id: 3 })

    await sendStudyInvitation(7, 9, 'Učimo zajedno?')
    expect(JSON.parse(fetchMock.mock.calls[0][1].body).message).toBe('Učimo zajedno?')
  })

  it.each([
    ['You cannot invite yourself', 'Ne možeš pozvati sebe'],
    ['Message is too long', 'Poruka je preduga (najviše 200 znakova)'],
    ["This user's profile is private", 'Ovaj profil je privatan'],
    ['This user is not available', 'Korisnik trenutno nije dostupan'],
    ['Invited user not found', 'Korisnik više ne postoji'],
    ['Invitation already sent', 'Poziv je već poslan'],
    ['Invitation is no longer pending', 'Na poziv je već odgovoreno'],
    ['Only the invited user can respond to this invitation', 'Na ovaj poziv ne možeš odgovoriti'],
    ['Invitation not found', 'Poziv više ne postoji'],
  ])('poruku "%s" prevodi na hrvatski', async (error, message) => {
    mockFetch(400, { error })
    await expect(sendStudyInvitation(7, 9)).rejects.toThrow(message)
  })

  it.each([
    [404, {}, 'Korisnik ne postoji, prijavi se ponovo'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch(status, body)
    await expect(sendStudyInvitation(7, 9)).rejects.toThrow(message)
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(sendStudyInvitation(7, 9)).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})

describe('ostali pozivi', () => {
  it('dohvaća pozive', async () => {
    const fetchMock = mockFetch(200, [{ id: 1 }])
    await expect(getStudyInvitations(7)).resolves.toEqual([{ id: 1 }])
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/study-invitations')
  })

  it('prihvaća poziv', async () => {
    const fetchMock = mockFetch(200, { status: 'ACCEPTED' })
    await acceptStudyInvitation(7, 5)
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/study-invitations/5/accept')
  })

  it('odbija poziv', async () => {
    const fetchMock = mockFetch(200, { status: 'REJECTED' })
    await rejectStudyInvitation(7, 5)
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/study-invitations/5/reject')
  })
})
