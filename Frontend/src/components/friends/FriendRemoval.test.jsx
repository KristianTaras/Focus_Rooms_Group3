import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import FriendsPanel from './FriendsPanel'

let notify = null
vi.mock('../../hooks/useFriendNotifications', () => ({
  useFriendNotifications: (_userId, handler) => { notify = handler },
}))

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

function json(data) {
  return { ok: true, status: 200, json: () => Promise.resolve(data) }
}

// Server: prijatelji dok se ne pozove DELETE, nakon toga prazan popis
function mockServer() {
  let friends = [{ userId: 8, username: 'james_c' }]
  globalThis.fetch = vi.fn((url, options = {}) => {
    if (options.method === 'DELETE') {
      friends = []
      return Promise.resolve({ ok: true, status: 204 })
    }
    if (url.endsWith('/friends')) return Promise.resolve(json(friends))
    return Promise.resolve(json([]))
  })
}

describe('Uklanjanje prijatelja (G3FR-366)', () => {
  it('traži potvrdu i uklanja prijatelja', async () => {
    mockServer()
    render(<FriendsPanel userId={7} />)

    fireEvent.click(await screen.findByRole('button', { name: 'Ukloni james_c iz prijatelja' }))
    expect(screen.getByRole('dialog')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Ukloni' }))

    await waitFor(() => expect(screen.queryByText('james_c')).toBeNull())
    expect(globalThis.fetch).toHaveBeenCalledWith('/api/users/7/friends/8', { method: 'DELETE' })
    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('Odustani ne uklanja prijatelja', async () => {
    mockServer()
    render(<FriendsPanel userId={7} />)

    fireEvent.click(await screen.findByRole('button', { name: 'Ukloni james_c iz prijatelja' }))
    fireEvent.click(screen.getByRole('button', { name: 'Odustani' }))

    expect(screen.queryByRole('dialog')).toBeNull()
    expect(screen.getByText('james_c')).toBeTruthy()
    expect(globalThis.fetch).not.toHaveBeenCalledWith('/api/users/7/friends/8', { method: 'DELETE' })
  })

  it('kad me drugi korisnik ukloni, popis se osvježi bez obavijesti', async () => {
    mockServer()
    render(<FriendsPanel userId={7} />)
    await screen.findByText('james_c')
    globalThis.fetch.mockImplementation((url) =>
      Promise.resolve(json(url.endsWith('/friends') ? [] : [])))

    notify({ type: 'FRIEND_REMOVED', request: { requesterUsername: 'james_c', addresseeUsername: 'emma_w' } })

    await waitFor(() => expect(screen.queryByText('james_c')).toBeNull())
    expect(screen.queryByRole('status')).toBeNull()
  })
})
