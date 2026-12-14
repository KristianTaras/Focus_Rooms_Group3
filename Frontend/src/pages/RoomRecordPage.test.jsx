import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../context/authContext'
import RoomRecordPage from './RoomRecordPage'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

const record = {
  roomId: 12, startTime: '2026-12-01T09:00:00Z', durationMinutes: 60, endsAt: '2026-12-01T10:00:00Z',
  status: 'CLOSED', subjectName: 'Programiranje', isPrivate: true, hostUsername: 'kiki',
  participants: [{ userId: 7, username: 'grga' }, { userId: 8, username: 'kiki' }],
  transcript: [
    { id: 1, senderId: 8, senderUsername: 'kiki', content: 'Bok, krećemo?', sentAt: '2026-12-01T09:01:00Z' },
    { id: 2, senderId: 7, senderUsername: 'grga', content: 'Može!', sentAt: '2026-12-01T09:02:00Z' },
  ],
}

function json(data, status = 200) {
  return { ok: status < 400, status, json: () => Promise.resolve(data) }
}

function renderPage() {
  const user = { id: 7, username: 'grga', email: 'g@example.com' }
  return render(
    <MemoryRouter initialEntries={['/povijest/12']}>
      <AuthContext.Provider value={{ user, login: () => {}, logout: () => {} }}>
        <Routes>
          <Route path="/povijest/:roomId" element={<RoomRecordPage />} />
        </Routes>
      </AuthContext.Provider>
    </MemoryRouter>,
  )
}

describe('RoomRecordPage', () => {
  it('prikazuje podatke, sudionike i transkript redom', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json(record)))
    renderPage()

    expect(await screen.findByText('Bok, krećemo?')).toBeTruthy()
    expect(globalThis.fetch.mock.calls[0][0]).toBe('/api/users/7/rooms/12/record')
    expect(screen.getByText('Sudionici (2)')).toBeTruthy()
    expect(screen.getByText('grga (ti)')).toBeTruthy()
    expect(screen.getByText('Programiranje')).toBeTruthy()
    expect(screen.getByText('Privatna')).toBeTruthy()

    const lines = screen.getByRole('list', { name: 'Transkript' }).querySelectorAll('li')
    expect(lines).toHaveLength(2)
    expect(lines[0].textContent).toContain('kiki: Bok, krećemo?')
    expect(lines[1].textContent).toContain('grga: Može!')
  })

  it('soba bez poruka', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json({ ...record, transcript: [] })))
    renderPage()

    expect(await screen.findByText('U ovoj sobi nije bilo poruka.')).toBeTruthy()
  })

  it('nesudionik dobije poruku da zapis vide samo sudionici', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(
      json({ error: 'Only participants of this room can see its record' }, 403)))
    renderPage()

    expect((await screen.findByRole('alert')).textContent).toBe('Ovaj zapis mogu vidjeti samo sudionici sobe')
    expect(screen.queryByText('Transkript')).toBeNull()
  })

  it('nepostojeća soba', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve(json({ error: 'Room not found' }, 404)))
    renderPage()

    expect((await screen.findByRole('alert')).textContent).toBe('Soba ne postoji')
  })
})
