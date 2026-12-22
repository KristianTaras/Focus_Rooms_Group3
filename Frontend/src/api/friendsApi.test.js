import { afterEach, describe, expect, it, vi } from 'vitest'
import {
  acceptFriendRequest,
  getFriends,
  getReceivedRequests,
  getRelation,
  rejectFriendRequest,
  removeFriend,
  sendFriendRequest,
} from './friendsApi'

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

describe('sendFriendRequest', () => {
  it('šalje zahtjev odabranom korisniku', async () => {
    const fetchMock = mockFetch(201, { id: 5 })

    await expect(sendFriendRequest(7, 9)).resolves.toEqual({ id: 5 })

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/friend-requests')
    expect(options.method).toBe('POST')
    expect(JSON.parse(options.body)).toEqual({ addresseeId: 9 })
  })

  it.each([
    ['You cannot send a friend request to yourself', 'Ne možeš sebi poslati zahtjev'],
    ['Friend request already sent', 'Zahtjev je već poslan'],
    ['This user has already sent you a friend request', 'Ovaj korisnik ti je već poslao zahtjev'],
    ['You are already friends', 'Već ste prijatelji'],
    ['Friend request is no longer pending', 'Na zahtjev je već odgovoreno'],
    ['Friend request not found', 'Zahtjev više ne postoji'],
    ['Only the recipient can respond to this friend request', 'Na ovaj zahtjev ne možeš odgovoriti'],
    ['You are not friends', 'Više niste prijatelji'],
    ['You cannot remove yourself', 'Ne možeš ukloniti sebe'],
  ])('poruku "%s" prevodi na hrvatski', async (error, message) => {
    mockFetch(400, { error })
    await expect(sendFriendRequest(7, 9)).rejects.toThrow(message)
  })

  it.each([
    [404, {}, 'Korisnik ne postoji'],
    [500, {}, 'Server nije dostupan, pokušaj kasnije'],
    [418, {}, 'Nešto nije u redu, pokušaj ponovo'],
    [400, { error: 'Nepoznata greška' }, 'Nešto nije u redu, pokušaj ponovo'],
  ])('status %i daje razumljivu poruku', async (status, body, message) => {
    mockFetch(status, body)
    await expect(sendFriendRequest(7, 9)).rejects.toThrow(message)
  })

  it('kad server nije dostupan javlja grešku mreže', async () => {
    globalThis.fetch = vi.fn().mockRejectedValue(new Error('offline'))
    await expect(sendFriendRequest(7, 9)).rejects.toThrow('Server nije dostupan, pokušaj kasnije')
  })
})

describe('ostali pozivi', () => {
  it('dohvaća primljene zahtjeve', async () => {
    const fetchMock = mockFetch(200, [{ id: 1 }])
    await expect(getReceivedRequests(7)).resolves.toEqual([{ id: 1 }])
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/friend-requests/received')
  })

  it('prihvaća zahtjev', async () => {
    const fetchMock = mockFetch(200, { status: 'ACCEPTED' })
    await expect(acceptFriendRequest(7, 5)).resolves.toEqual({ status: 'ACCEPTED' })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/friend-requests/5/accept')
  })

  it('odbija zahtjev', async () => {
    const fetchMock = mockFetch(200, { status: 'REJECTED' })
    await rejectFriendRequest(7, 5)
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/friend-requests/5/reject')
  })

  it('dohvaća popis prijatelja', async () => {
    const fetchMock = mockFetch(200, [])
    await getFriends(7)
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/friends')
  })

  it('dohvaća odnos s drugim korisnikom', async () => {
    const fetchMock = mockFetch(200, { relation: 'FRIENDS' })
    await expect(getRelation(7, 9)).resolves.toEqual({ relation: 'FRIENDS' })
    expect(fetchMock.mock.calls[0][0]).toBe('/api/users/7/friends/9/relation')
  })

  it('uklanja prijatelja i na 204 vraća null', async () => {
    const fetchMock = mockFetch(204)
    await expect(removeFriend(7, 9)).resolves.toBeNull()

    const [url, options] = fetchMock.mock.calls[0]
    expect(url).toBe('/api/users/7/friends/9')
    expect(options.method).toBe('DELETE')
  })
})
