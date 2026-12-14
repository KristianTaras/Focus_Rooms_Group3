import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import RecommendationsPanel from './RecommendationsPanel'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

const ana = {
  userId: 8, username: 'ana_h', firstName: 'Ana', lastName: 'Horvat',
  studyProgram: 'Programsko inženjerstvo', studyYear: 3, reason: 'Zajednički predmeti: Baze podataka',
}
const zoran = { userId: 9, username: 'zoran', firstName: null, lastName: null, reason: 'Zajednički prijatelji: 2' }

function json(data, status = 200) {
  return { ok: status < 400, status, json: () => Promise.resolve(data) }
}

function mockServer({ list = [ana, zoran], sendResponse = json({ id: 1, status: 'PENDING' }, 201) } = {}) {
  globalThis.fetch = vi.fn((url, options = {}) => {
    if (options.method === 'POST') return Promise.resolve(sendResponse)
    return Promise.resolve(json(list))
  })
}

function postCall() {
  return globalThis.fetch.mock.calls.find(([, options]) => options?.method === 'POST')
}

describe('RecommendationsPanel', () => {
  it('prikazuje kartice preporuka s razlogom i gumbom Pozovi', async () => {
    mockServer()
    render(<RecommendationsPanel userId={7} />)

    expect(await screen.findByText('Ana Horvat')).toBeTruthy()
    expect(screen.getByText('Zajednički predmeti: Baze podataka')).toBeTruthy()
    expect(screen.getByText('zoran')).toBeTruthy()
    expect(screen.getAllByRole('button', { name: 'Pozovi' })).toHaveLength(2)
    expect(globalThis.fetch.mock.calls[0][0]).toBe('/api/users/7/recommendations?basis=subjects&limit=5')
  })

  it('promjena osnove preporuke traži novu listu', async () => {
    mockServer()
    render(<RecommendationsPanel userId={7} />)
    await screen.findByText('Ana Horvat')

    fireEvent.change(screen.getByLabelText('Preporuči po'), { target: { value: 'friends' } })

    await waitFor(() => expect(globalThis.fetch.mock.calls.at(-1)[0]).toContain('basis=friends'))
  })

  it('Pozovi traži potvrdu, šalje poziv i označi osobu kao pozvanu', async () => {
    mockServer()
    render(<RecommendationsPanel userId={7} />)

    fireEvent.click((await screen.findAllByRole('button', { name: 'Pozovi' }))[0])
    expect(screen.getByRole('dialog')).toBeTruthy()
    expect(screen.getByText(/Pozvati Ana Horvat da učite zajedno/)).toBeTruthy()
    expect(postCall()).toBeUndefined()

    const dialogButtons = screen.getByRole('dialog').querySelectorAll('button')
    fireEvent.click(dialogButtons[dialogButtons.length - 1])

    expect(await screen.findByText('Poslano ✓')).toBeTruthy()
    expect(screen.queryByRole('dialog')).toBeNull()
    expect(postCall()[0]).toBe('/api/users/7/study-invitations')
    expect(JSON.parse(postCall()[1].body)).toMatchObject({ recipientId: 8 })
  })

  it('Odustani zatvara potvrdu bez slanja', async () => {
    mockServer()
    render(<RecommendationsPanel userId={7} />)

    fireEvent.click((await screen.findAllByRole('button', { name: 'Pozovi' }))[0])
    fireEvent.click(screen.getByRole('button', { name: 'Odustani' }))

    expect(screen.queryByRole('dialog')).toBeNull()
    expect(postCall()).toBeUndefined()
  })

  it('greška pri slanju ostaje u dijalogu, prevedena', async () => {
    mockServer({ sendResponse: json({ error: 'Invitation already sent' }, 409) })
    render(<RecommendationsPanel userId={7} />)

    fireEvent.click((await screen.findAllByRole('button', { name: 'Pozovi' }))[0])
    const dialogButtons = screen.getByRole('dialog').querySelectorAll('button')
    fireEvent.click(dialogButtons[dialogButtons.length - 1])

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Poziv je već poslan'))
    expect(screen.queryByText('Poslano ✓')).toBeNull()
  })

  it('bez preporuka prikazuje savjet', async () => {
    mockServer({ list: [] })
    render(<RecommendationsPanel userId={7} />)

    expect(await screen.findByText(/Nema preporuka/)).toBeTruthy()
  })
})
