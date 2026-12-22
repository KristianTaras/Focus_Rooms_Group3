import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../../context/authContext'
import RequireAuth from './RequireAuth'

afterEach(cleanup)

function renderWithUser(user) {
  render(
    <AuthContext.Provider value={{ user, login: vi.fn(), logout: vi.fn() }}>
      <MemoryRouter initialEntries={['/tajno']}>
        <Routes>
          <Route element={<RequireAuth />}>
            <Route path="/tajno" element={<p>Zaštićeni sadržaj</p>} />
          </Route>
          <Route path="/login" element={<p>Prijava</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('RequireAuth', () => {
  it('prijavljenom korisniku prikazuje sadržaj', () => {
    renderWithUser({ id: 7, username: 'ana_k' })
    expect(screen.getByText('Zaštićeni sadržaj')).toBeTruthy()
  })

  it('neprijavljenog šalje na prijavu', () => {
    renderWithUser(null)
    expect(screen.getByText('Prijava')).toBeTruthy()
    expect(screen.queryByText('Zaštićeni sadržaj')).toBeNull()
  })
})
