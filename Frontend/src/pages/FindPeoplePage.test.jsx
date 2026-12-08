import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import { AuthContext } from '../context/authContext'
import FindPeoplePage from './FindPeoplePage'

const ana = {
  userId: 8, username: 'ana_h', firstName: 'Ana', lastName: 'Horvat',
  studyProgram: 'Programsko inženjerstvo', studyYear: 3,
}
const zoran = { userId: 9, username: 'zoran', firstName: null, lastName: null, studyProgram: null, studyYear: null }

function json(data) {
  return { ok: true, status: 200, json: () => Promise.resolve(data) }
}

function page(results, extra = {}) {
  return { results, page: 0, size: 10, totalResults: results.length, totalPages: 1, ...extra }
}

// Odgovori servera: pretraga vraća zadanu stranicu, gumb "Dodaj" dobiva vezu NONE
function mockServer(searchPage) {
  globalThis.fetch = vi.fn((url) => {
    if (url.includes('/search?')) return Promise.resolve(json(searchPage))
    if (url.includes('/relation')) return Promise.resolve(json({ relation: 'NONE' }))
    return Promise.resolve(json({}))
  })
}

function searchUrls() {
  return globalThis.fetch.mock.calls.map(([url]) => url).filter((url) => url.includes('/search?'))
}

function renderPage() {
  const user = { id: 7, username: 'emma_w', email: 'emma@example.com' }
  return render(
    <AuthContext.Provider value={{ user, login: () => {}, logout: () => {} }}>
      <FindPeoplePage />
    </AuthContext.Provider>,
  )
}

beforeEach(() => vi.restoreAllMocks())
afterEach(cleanup)

describe('FindPeoplePage', () => {
  it('prikazuje rezultate s imenom, studijem i gumbom za dodavanje', async () => {
    mockServer(page([ana, zoran]))
    renderPage()

    expect(await screen.findByText('Ana Horvat')).toBeTruthy()
    expect(screen.getByText('@ana_h · Programsko inženjerstvo · 3. godina')).toBeTruthy()
    expect(screen.getByText('@zoran · Profil još nije ispunjen')).toBeTruthy()
    expect(await screen.findAllByText('Dodaj prijatelja')).toHaveLength(2)
    expect(screen.getByText('Pronađeno: 2')).toBeTruthy()
  })

  it('šalje upisani tekst i odabrani filtar serveru', async () => {
    mockServer(page([ana]))
    renderPage()
    await screen.findByText('Ana Horvat')

    fireEvent.change(screen.getByLabelText('Pretraga'), { target: { value: 'ana' } })
    fireEvent.change(screen.getByLabelText('Godina'), { target: { value: '3' } })

    await waitFor(() => {
      const last = searchUrls().at(-1)
      expect(last).toContain('/api/users/7/search?')
      expect(last).toContain('q=ana')
      expect(last).toContain('studyYear=3')
      expect(last).toContain('page=0')
    })
  })

  it('prikazuje poruku kad nema rezultata', async () => {
    mockServer(page([]))
    renderPage()

    expect(await screen.findByText('Nema korisnika koji odgovaraju pretrazi.')).toBeTruthy()
  })

  it('na klik "Sljedeća" traži drugu stranicu', async () => {
    mockServer(page([ana], { totalResults: 12, totalPages: 2 }))
    renderPage()
    await screen.findByText('Stranica 1 od 2')

    fireEvent.click(screen.getByText('Sljedeća →'))

    await waitFor(() => expect(searchUrls().at(-1)).toContain('page=1'))
  })

  it('prikazuje grešku servera', async () => {
    globalThis.fetch = vi.fn(() => Promise.resolve({ ok: false, status: 500, json: () => Promise.resolve({}) }))
    renderPage()

    expect(await screen.findByRole('alert')).toBeTruthy()
    expect(screen.getByRole('alert').textContent).toBe('Server nije dostupan, pokušaj kasnije')
  })
})
