import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import AuthProvider from '../context/AuthProvider'
import LoginPage from './LoginPage'

vi.mock('./AuthPage', () => ({
  default: ({ onLogin, onRegistered }) => (
    <div>
      <p>Zaslon prijave</p>
      <button type="button" onClick={() => onLogin({ id: 7, username: 'ana_k' })}>Prijavi se</button>
      <button type="button" onClick={() => onRegistered({ id: 8, username: 'ivan_p' })}>Registriraj se</button>
    </div>
  ),
}))

afterEach(() => {
  cleanup()
  localStorage.clear()
})

function renderLoginPage() {
  render(
    <AuthProvider>
      <MemoryRouter initialEntries={['/login']}>
        <Routes>
          <Route path="/login" element={<LoginPage />} />
          <Route path="/" element={<p>Početna</p>} />
          <Route path="/dovrsi-profil" element={<p>Dovrši profil</p>} />
        </Routes>
      </MemoryRouter>
    </AuthProvider>,
  )
}

describe('LoginPage', () => {
  it('neprijavljenom prikazuje zaslon prijave', () => {
    renderLoginPage()
    expect(screen.getByText('Zaslon prijave')).toBeTruthy()
  })

  it('nakon prijave vodi na početnu', () => {
    renderLoginPage()

    fireEvent.click(screen.getByRole('button', { name: 'Prijavi se' }))
    expect(screen.getByText('Početna')).toBeTruthy()
  })

  it('nakon registracije vodi na dovršavanje profila', () => {
    renderLoginPage()

    fireEvent.click(screen.getByRole('button', { name: 'Registriraj se' }))
    expect(screen.getByText('Dovrši profil')).toBeTruthy()
  })

  it('već prijavljenog odmah preusmjerava', () => {
    localStorage.setItem('focusrooms.user', JSON.stringify({ id: 7, username: 'ana_k' }))
    renderLoginPage()

    expect(screen.getByText('Početna')).toBeTruthy()
    expect(screen.queryByText('Zaslon prijave')).toBeNull()
  })
})
