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
const study = {
  id: 3, senderId: 9, senderUsername: 'ana_h', recipientId: 7, recipientUsername: 'grga',
  message: 'Učimo zajedno Baze?', status: 'PENDING', createdAt: '2026-12-14T17:00:00Z',
}

function json(data, status = 200) {
  return { ok: status < 400, status, json: () => Promise.resolve(data) }
}

// Server: odvojeno pozivnice u sobe i pozivi na učenje; POST odgovori se mogu zadati
function mockServer({ rooms = [], studies = [], post = null } = {}) {
  const state = { rooms, studies }
  globalThis.fetch = vi.fn((url, options = {}) => {
    if (options.method === 'POST') return Promise.resolve(post ? post(url, state) : json({}))
    if (url.endsWith('/study-invitations')) return Promise.resolve(json(state.studies))
    return Promise.resolve(json(state.rooms))
  })
  return state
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
  it('bez pozivnica prikazuje poruku i učitava obje vrste', async () => {
    mockServer()
    renderPanel()

    expect(await screen.findByText('Nemaš pozivnica.')).toBeTruthy()
    const urls = globalThis.fetch.mock.calls.map(([url]) => url)
    expect(urls).toContain('/api/users/7/invitations')
    expect(urls).toContain('/api/users/7/study-invitations')
  })

  it('prikazuje pozivnicu u sobu s domaćinom, trajanjem i gumbima', async () => {
    mockServer({ rooms: [pending] })
    renderPanel()

    expect(await screen.findByText('kiki')).toBeTruthy()
    expect(screen.getByText(/1 h 30 min/)).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Prihvati' })).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Odbij' })).toBeTruthy()
  })

  it('Prihvati pozivnicu u sobu nudi link na sobu', async () => {
    mockServer({
      rooms: [pending],
      post: (url, state) => {
        state.rooms = [{ ...pending, status: 'ACCEPTED' }]
        return json(state.rooms[0])
      },
    })
    renderPanel()

    fireEvent.click(await screen.findByRole('button', { name: 'Prihvati' }))

    const link = await screen.findByRole('link', { name: 'Otvori sobu →' })
    expect(link.getAttribute('href')).toBe('/sobe/12')
    expect(globalThis.fetch.mock.calls.some(([url]) => url === '/api/users/7/invitations/3/accept')).toBe(true)
  })

  it('prikazuje poziv na zajedničko učenje s porukom', async () => {
    mockServer({ studies: [study] })
    renderPanel()

    expect(await screen.findByText('ana_h')).toBeTruthy()
    expect(screen.getByText(/te poziva na zajedničko učenje/)).toBeTruthy()
    expect(screen.getByText('„Učimo zajedno Baze?”')).toBeTruthy()
  })

  it('Prihvati poziv na učenje šalje zahtjev i poziv nestaje', async () => {
    mockServer({
      studies: [study],
      post: (url, state) => {
        state.studies = []
        return json({ ...study, status: 'ACCEPTED' })
      },
    })
    renderPanel()

    fireEvent.click(await screen.findByRole('button', { name: 'Prihvati' }))

    expect(await screen.findByText('Nemaš pozivnica.')).toBeTruthy()
    expect(globalThis.fetch.mock.calls.some(([url]) => url === '/api/users/7/study-invitations/3/accept')).toBe(true)
  })

  it('Odbij poziv na učenje šalje zahtjev', async () => {
    mockServer({
      studies: [study],
      post: (url, state) => {
        state.studies = []
        return json({ ...study, status: 'REJECTED' })
      },
    })
    renderPanel()

    fireEvent.click(await screen.findByRole('button', { name: 'Odbij' }))

    expect(await screen.findByText('Nemaš pozivnica.')).toBeTruthy()
    expect(globalThis.fetch.mock.calls.some(([url]) => url === '/api/users/7/study-invitations/3/reject')).toBe(true)
  })

  it('obavijest o novoj pozivnici u sobu prikazuje poruku i ponovo učitava', async () => {
    const state = mockServer()
    renderPanel()
    await screen.findByText('Nemaš pozivnica.')
    state.rooms = [pending]

    act(() => notify({ type: 'ROOM_INVITATION_RECEIVED', invitation: pending }))

    expect((await screen.findByRole('status')).textContent).toContain('kiki te poziva u sobu')
    await waitFor(() => expect(screen.getByRole('button', { name: 'Prihvati' })).toBeTruthy())
  })

  it('obavijest o pozivu na učenje i o prihvaćenom pozivu', async () => {
    const state = mockServer()
    renderPanel()
    await screen.findByText('Nemaš pozivnica.')
    state.studies = [study]

    act(() => notify({ type: 'STUDY_GROUP_INVITATION_RECEIVED', invitation: study }))
    expect((await screen.findByRole('status')).textContent).toContain('ana_h te poziva na zajedničko učenje')
    await waitFor(() => expect(screen.getByRole('button', { name: 'Prihvati' })).toBeTruthy())

    act(() => notify({ type: 'STUDY_GROUP_INVITATION_ACCEPTED', invitation: { ...study, recipientUsername: 'kiki' } }))
    await waitFor(() =>
      expect(screen.getByRole('status').textContent).toContain('kiki je prihvatio tvoj poziv na učenje'))
  })

  it('obavijest nestaje nakon što se odgovori na poziv', async () => {
    const state = mockServer({
      post: (url, current) => {
        current.studies = []
        return json({ ...study, status: 'ACCEPTED' })
      },
    })
    renderPanel()
    await screen.findByText('Nemaš pozivnica.')
    state.studies = [study]

    act(() => notify({ type: 'STUDY_GROUP_INVITATION_RECEIVED', invitation: study }))
    expect(await screen.findByRole('status')).toBeTruthy()

    fireEvent.click(await screen.findByRole('button', { name: 'Prihvati' }))

    await waitFor(() => expect(screen.queryByRole('status')).toBeNull())
  })

  it('obavijest ostaje ako odgovor ne uspije', async () => {
    const state = mockServer({ post: () => json({ error: 'Invitation not found' }, 404) })
    renderPanel()
    await screen.findByText('Nemaš pozivnica.')
    state.studies = [study]

    act(() => notify({ type: 'STUDY_GROUP_INVITATION_RECEIVED', invitation: study }))
    fireEvent.click(await screen.findByRole('button', { name: 'Odbij' }))

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Poziv više ne postoji'))
    expect(screen.getByRole('status')).toBeTruthy()
  })

  it('obavijesti o prijateljstvima ignorira', async () => {
    mockServer()
    renderPanel()
    await screen.findByText('Nemaš pozivnica.')
    const callsBefore = globalThis.fetch.mock.calls.length

    act(() => notify({ type: 'FRIEND_REQUEST_RECEIVED', request: {} }))

    expect(screen.queryByRole('status')).toBeNull()
    expect(globalThis.fetch.mock.calls.length).toBe(callsBefore)
  })

  it('prevodi grešku servera', async () => {
    mockServer({ rooms: [pending], post: () => json({ error: 'Room is already closed' }, 409) })
    renderPanel()

    fireEvent.click(await screen.findByRole('button', { name: 'Prihvati' }))

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Soba je već završila'))
  })
})
