import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { AuthContext } from '../context/authContext'
import AdminRoomsPage from './AdminRoomsPage'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

const rooms = [
  {
    roomId: 1, startTime: '2026-12-01T09:00:00Z', durationMinutes: 60, status: 'ACTIVE',
    subjectName: 'Baze podataka', hostUsername: 'ana', participantCount: 3,
  },
  {
    roomId: 2, startTime: '2026-11-30T09:00:00Z', durationMinutes: 30, status: 'CLOSED',
    subjectName: null, hostUsername: 'jan', participantCount: 1,
  },
]

function json(data, status = 200) {
  return { ok: status < 400, status, json: () => Promise.resolve(data) }
}

function renderPage() {
  const user = { id: 7, username: 'admin', email: 'admin@example.com', role: 'ADMIN' }
  return render(
    <MemoryRouter>
      <AuthContext.Provider value={{ user, login: () => {}, logout: () => {} }}>
        <AdminRoomsPage />
      </AuthContext.Provider>
    </MemoryRouter>,
  )
}

describe('AdminRoomsPage', () => {
  it('prikazuje status soba na hrvatskom', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json(rooms)))

    renderPage()

    expect(await screen.findByText('Aktivna')).toBeTruthy()
    expect(screen.getByText('Završena')).toBeTruthy()
    expect(screen.getByText('bez teme')).toBeTruthy()
  })

  it('filtar šalje odabrani status na server', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json(rooms)))

    renderPage()
    await screen.findByText('Aktivna')
    fireEvent.change(screen.getByLabelText('Status'), { target: { value: 'CLOSED' } })

    await waitFor(() => {
      const urls = globalThis.fetch.mock.calls.map(([url]) => url)
      expect(urls.some((url) => url.includes('status=CLOSED'))).toBe(true)
    })
  })

  it('korisnik koji nije administrator dobije poruku', async () => {
    globalThis.fetch = vi.fn(() =>
      Promise.resolve(json({ error: 'Only an administrator can see all rooms' }, 403)))

    renderPage()

    expect(await screen.findByText('Ovaj popis vidi samo administrator')).toBeTruthy()
  })
})
