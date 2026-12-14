import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import { AuthContext } from '../context/authContext'
import HistoryPage from './HistoryPage'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

const room = {
  roomId: 12, startTime: '2026-12-01T09:00:00Z', durationMinutes: 90, subjectId: 6,
  subjectName: 'Baze podataka', isPrivate: false, hostUsername: 'kiki', participantCount: 3, messageCount: 14,
}

function json(data, status = 200) {
  return { ok: status < 400, status, json: () => Promise.resolve(data) }
}

function page(results, extra = {}) {
  return { results, page: 0, size: 10, totalResults: results.length, totalPages: 1, ...extra }
}

function mockServer(history = page([room])) {
  globalThis.fetch = vi.fn((url) => {
    if (url === '/api/subjects') return Promise.resolve(json([{ id: 6, name: 'Baze podataka' }]))
    return Promise.resolve(typeof history === 'function' ? history(url) : json(history))
  })
}

function historyUrls() {
  return globalThis.fetch.mock.calls.map(([url]) => url).filter((url) => url.includes('/rooms?'))
}

function renderPage() {
  const user = { id: 7, username: 'grga', email: 'g@example.com' }
  return render(
    <MemoryRouter>
      <AuthContext.Provider value={{ user, login: () => {}, logout: () => {} }}>
        <HistoryPage />
      </AuthContext.Provider>
    </MemoryRouter>,
  )
}

describe('HistoryPage', () => {
  it('prikazuje održane sobe s temom, domaćinom i brojkama, s linkom na zapis', async () => {
    mockServer()
    renderPage()

    expect(await screen.findByText(/domaćin kiki/)).toBeTruthy()
    expect(screen.getByText(/sudionika: 3 · poruka: 14/)).toBeTruthy()
    expect(screen.getByText('Baze podataka', { selector: '.room-badge' })).toBeTruthy()
    expect(screen.getByRole('link').getAttribute('href')).toBe('/povijest/12')
    expect(historyUrls()[0]).toBe('/api/users/7/rooms?page=0&size=10')
  })

  it('filtri šalju datum i temu i kreću od prve stranice', async () => {
    mockServer()
    renderPage()
    await screen.findByText(/domaćin kiki/)

    fireEvent.change(screen.getByLabelText('Od'), { target: { value: '2026-12-01' } })
    fireEvent.change(screen.getByLabelText('Do'), { target: { value: '2026-12-31' } })
    await screen.findByRole('option', { name: 'Baze podataka' })
    fireEvent.change(screen.getByLabelText('Tema'), { target: { value: '6' } })

    await waitFor(() => {
      const last = historyUrls().at(-1)
      expect(last).toContain('from=2026-12-01')
      expect(last).toContain('to=2026-12-31')
      expect(last).toContain('subjectId=6')
      expect(last).toContain('page=0')
    })
  })

  it('stranice', async () => {
    mockServer(page([room], { totalResults: 12, totalPages: 2 }))
    renderPage()

    fireEvent.click(await screen.findByText('Sljedeća →'))

    await waitFor(() => expect(historyUrls().at(-1)).toContain('page=1'))
  })

  it('bez soba prikazuje poruku', async () => {
    mockServer(page([]))
    renderPage()

    expect(await screen.findByText('Nema održanih soba za odabrane filtre.')).toBeTruthy()
  })

  it('prevodi grešku za krivi raspon datuma', async () => {
    mockServer(() => json({ error: "Date 'from' must not be after 'to'" }, 400))
    renderPage()

    expect((await screen.findByRole('alert')).textContent).toBe('Datum "od" ne smije biti nakon datuma "do"')
  })
})
