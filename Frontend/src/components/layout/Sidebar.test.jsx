import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../../context/authContext'
import Sidebar from './Sidebar'

vi.mock('../friends/FriendsPanel', () => ({ default: () => <p>Popis prijatelja</p> }))
vi.mock('../invitations/InvitationsPanel', () => ({ default: () => <p>Popis pozivnica</p> }))
vi.mock('../recommendations/RecommendationsPanel', () => ({ default: () => <p>Popis preporuka</p> }))

afterEach(cleanup)

function renderSidebar() {
  const logout = vi.fn()
  render(
    <AuthContext.Provider value={{ user: { id: 7, username: 'ana_k' }, login: vi.fn(), logout }}>
      <MemoryRouter initialEntries={['/']}>
        <Routes>
          <Route path="/" element={<Sidebar />} />
          <Route path="/login" element={<p>Prijava</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
  return { logout }
}

describe('Sidebar', () => {
  it('prikazuje korisnika i inicijale', () => {
    renderSidebar()

    expect(screen.getByText('ana_k')).toBeTruthy()
    expect(screen.getByText('AN')).toBeTruthy()
    expect(screen.getByText('Nisi u sobi')).toBeTruthy()
  })

  it('prikazuje sve tri sekcije', () => {
    renderSidebar()

    expect(screen.getByText('Popis pozivnica')).toBeTruthy()
    expect(screen.getByText('Popis prijatelja')).toBeTruthy()
    expect(screen.getByText('Popis preporuka')).toBeTruthy()
  })

  it('odjava odjavljuje korisnika i vodi na prijavu', () => {
    const { logout } = renderSidebar()

    fireEvent.click(screen.getByRole('button', { name: 'Odjava' }))

    expect(logout).toHaveBeenCalled()
    expect(screen.getByText('Prijava')).toBeTruthy()
  })
})
