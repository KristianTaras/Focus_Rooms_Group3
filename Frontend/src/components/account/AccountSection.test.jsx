import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, within } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../../context/authContext'
import AccountSection from './AccountSection'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

function renderSection() {
  const logout = vi.fn()
  render(
    <AuthContext.Provider value={{ user: { id: 7, username: 'emma_w' }, login: vi.fn(), logout }}>
      <MemoryRouter initialEntries={['/postavke']}>
        <Routes>
          <Route path="/postavke" element={<AccountSection userId={7} />} />
          <Route path="/login" element={<p>Prijava</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
  return { logout }
}

function confirmWithPassword(buttonName, confirmName) {
  fireEvent.click(screen.getByRole('button', { name: buttonName }))
  fireEvent.change(screen.getByLabelText('Lozinka'), { target: { value: 'Sunflower#482' } })
  fireEvent.click(within(screen.getByRole('dialog')).getByRole('button', { name: confirmName }))
}

describe('AccountSection', () => {
  it('brisanje traži potvrdu, prikazuje poruku i zatim odjavljuje', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 204 })
    const { logout } = renderSection()

    confirmWithPassword('Izbriši račun', 'Izbriši račun')

    expect(await screen.findByText('Račun je izbrisan')).toBeTruthy()
    const [url, options] = globalThis.fetch.mock.calls[0]
    expect(url).toBe('/api/users/7/account/delete')
    expect(JSON.parse(options.body)).toEqual({ password: 'Sunflower#482' })
    expect(logout).not.toHaveBeenCalled()

    fireEvent.click(screen.getByRole('button', { name: 'U redu' }))

    expect(logout).toHaveBeenCalledOnce()
    expect(screen.getByText('Prijava')).toBeTruthy()
  })

  it('deaktivacija šalje zahtjev na deactivate endpoint', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: true, status: 200, json: () => Promise.resolve({ userId: 7, status: 'DEACTIVATED' }),
    })
    renderSection()

    confirmWithPassword('Deaktiviraj račun', 'Deaktiviraj')

    expect(await screen.findByText('Račun je deaktiviran')).toBeTruthy()
    expect(globalThis.fetch.mock.calls[0][0]).toBe('/api/users/7/account/deactivate')
  })

  it('kriva lozinka ostavlja korisnika prijavljenim', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false, status: 400, json: () => Promise.resolve({ error: 'Password is incorrect' }),
    })
    const { logout } = renderSection()

    confirmWithPassword('Izbriši račun', 'Izbriši račun')

    expect((await screen.findByRole('alert')).textContent).toBe('Lozinka nije točna')
    expect(logout).not.toHaveBeenCalled()
  })
})
