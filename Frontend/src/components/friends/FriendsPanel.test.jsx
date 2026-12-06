import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import FriendsPanel from './FriendsPanel'

// WebSocket se u testu ne otvara; spremamo handler da možemo simulirati obavijest
let notify = null
vi.mock('../../hooks/useFriendNotifications', () => ({
  useFriendNotifications: (_userId, handler) => { notify = handler },
}))

const request = { id: 5, requesterId: 8, requesterUsername: 'james_c', addresseeId: 7, addresseeUsername: 'emma_w' }

function json(data) {
  return { ok: true, status: 200, json: () => Promise.resolve(data) }
}

// Odgovori servera ovisno o adresi
function mockServer({ friends = [], received = [] } = {}) {
  globalThis.fetch = vi.fn((url, options = {}) => {
    if (url.endsWith('/friends')) return Promise.resolve(json(friends))
    if (url.endsWith('/received')) return Promise.resolve(json(received))
    if (options.method === 'POST') return Promise.resolve(json({ ...request, status: 'ACCEPTED' }))
    return Promise.resolve(json([]))
  })
}

beforeEach(() => { notify = null })
afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

describe('FriendsPanel', () => {
  it('bez prijatelja prikazuje poruku', async () => {
    mockServer()
    render(<FriendsPanel userId={7} />)

    expect(await screen.findByText(/Još nemaš prijatelja/)).toBeTruthy()
  })

  it('prikazuje primljene zahtjeve s brojem i gumbima', async () => {
    mockServer({ received: [request] })
    render(<FriendsPanel userId={7} />)

    expect(await screen.findByText('james_c')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Prihvati' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Odbij' })).toBeTruthy()
  })

  it('Prihvati šalje zahtjev na accept endpoint', async () => {
    mockServer({ received: [request] })
    render(<FriendsPanel userId={7} />)

    fireEvent.click(await screen.findByRole('button', { name: 'Prihvati' }))

    await waitFor(() => expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/users/7/friend-requests/5/accept', { method: 'POST' }))
  })

  it('Odbij šalje zahtjev na reject endpoint', async () => {
    mockServer({ received: [request] })
    render(<FriendsPanel userId={7} />)

    fireEvent.click(await screen.findByRole('button', { name: 'Odbij' }))

    await waitFor(() => expect(globalThis.fetch).toHaveBeenCalledWith(
      '/api/users/7/friend-requests/5/reject', { method: 'POST' }))
  })

  it('obavijest o novom zahtjevu prikazuje poruku', async () => {
    mockServer()
    render(<FriendsPanel userId={7} />)
    await screen.findByText(/Još nemaš prijatelja/)

    notify({ type: 'FRIEND_REQUEST_RECEIVED', request })

    expect(await screen.findByRole('status')).toBeTruthy()
    expect(screen.getByRole('status').textContent).toContain('james_c ti je poslao zahtjev za prijateljstvo')
  })
})
