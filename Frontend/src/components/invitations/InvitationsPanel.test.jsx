import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import InvitationsPanel from './InvitationsPanel'

// WebSocket se u testu ne otvara; spremamo handler da možemo simulirati obavijest
let notify = null
vi.mock('../../hooks/useFriendNotifications', () => ({
  useFriendNotifications: (_userId, handler) => { notify = handler },
}))

const pending = {
  id: 3, roomId: 12, hostId: 8, hostUsername: 'kiki', recipientId: 7, recipientUsername: 'grga',
  status: 'PENDING', startTime: '2026-12-20T17:30:00Z', durationMinutes: 90, roomStatus: 'SCHEDULED',
  createdAt: '2026-12-08T19:00:00Z',
}

function json(data, status = 200) {
  return { ok: status < 400, status, json: () => Promise.resolve(data) }
}

function renderPanel() {
  return render(
    <MemoryRouter>
      <InvitationsPanel userId={7} />
    </MemoryRouter>,
  )
}

beforeEach(() => { notify = null })
afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

describe('InvitationsPanel', () => {
  it('bez pozivnica prikazuje poruku', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json([])))
    renderPanel()

    expect(await screen.findByText('Nemaš pozivnica.')).toBeTruthy()
    expect(globalThis.fetch.mock.calls[0][0]).toBe('/api/users/7/invitations')
  })

  it('prikazuje pozivnicu s domaćinom, trajanjem i gumbima', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json([pending])))
    renderPanel()

    expect(await screen.findByText('kiki')).toBeTruthy()
    expect(screen.getByText(/1 h 30 min/)).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Prihvati' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Odbij' })).toBeTruthy()
  })

  it('Prihvati šalje zahtjev i nakon toga nudi link na sobu', async () => {
    let accepted = false
    globalThis.fetch = vi.fn((url, options = {}) => {
      if (options.method === 'POST') {
        accepted = true
        return Promise.resolve(json({ ...pending, status: 'ACCEPTED' }))
      }
      return Promise.resolve(json([accepted ? { ...pending, status: 'ACCEPTED' } : pending]))
    })
    renderPanel()

    fireEvent.click(await screen.findByRole('button', { name: 'Prihvati' }))

    const link = await screen.findByRole('link', { name: 'Otvori sobu →' })
    expect(link.getAttribute('href')).toBe('/sobe/12')
    expect(globalThis.fetch.mock.calls.some(([url]) => url === '/api/users/7/invitations/3/accept')).toBe(true)
  })

  it('Odbij šalje zahtjev i pozivnica nestaje', async () => {
    let rejected = false
    globalThis.fetch = vi.fn((url, options = {}) => {
      if (options.method === 'POST') {
        rejected = true
        return Promise.resolve(json({ ...pending, status: 'REJECTED' }))
      }
      return Promise.resolve(json(rejected ? [] : [pending]))
    })
    renderPanel()

    fireEvent.click(await screen.findByRole('button', { name: 'Odbij' }))

    expect(await screen.findByText('Nemaš pozivnica.')).toBeTruthy()
    expect(globalThis.fetch.mock.calls.some(([url]) => url === '/api/users/7/invitations/3/reject')).toBe(true)
  })

  it('obavijest o novoj pozivnici prikazuje poruku i ponovo učitava popis', async () => {
    globalThis.fetch = vi.fn()
      .mockResolvedValueOnce(json([]))
      .mockResolvedValueOnce(json([pending]))
    renderPanel()
    await screen.findByText('Nemaš pozivnica.')

    act(() => notify({ type: 'ROOM_INVITATION_RECEIVED', invitation: pending }))

    expect(await screen.findByRole('status')).toBeTruthy()
    expect(screen.getByRole('status').textContent).toContain('kiki te poziva u sobu')
    await waitFor(() => expect(screen.getByRole('button', { name: 'Prihvati' })).toBeTruthy())
  })

  it('obavijesti o prijateljstvima ignorira', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json([])))
    renderPanel()
    await screen.findByText('Nemaš pozivnica.')

    act(() => notify({ type: 'FRIEND_REQUEST_RECEIVED', request: {} }))

    expect(screen.queryByRole('status')).toBeNull()
    expect(globalThis.fetch).toHaveBeenCalledTimes(1)
  })

  it('prevodi grešku servera', async () => {
    globalThis.fetch = vi.fn((url, options = {}) => {
      if (options.method === 'POST') {
        return Promise.resolve(json({ error: 'Room is already closed' }, 409))
      }
      return Promise.resolve(json([pending]))
    })
    renderPanel()

    fireEvent.click(await screen.findByRole('button', { name: 'Prihvati' }))

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Soba je već završila'))
  })
})
