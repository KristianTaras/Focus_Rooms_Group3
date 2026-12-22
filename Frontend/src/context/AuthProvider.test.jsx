import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import AuthProvider from './AuthProvider'
import { useAuth } from './authContext'

const STORAGE_KEY = 'focusrooms.user'

afterEach(() => {
  cleanup()
  localStorage.clear()
  vi.restoreAllMocks()
})

function Probe() {
  const { user, login, logout } = useAuth()
  return (
    <div>
      <p>Korisnik: {user ? user.username : 'nitko'}</p>
      <button type="button" onClick={() => login({ id: 7, username: 'ana_k' })}>Prijavi</button>
      <button type="button" onClick={logout}>Odjavi</button>
    </div>
  )
}

function renderProvider() {
  render(
    <AuthProvider>
      <Probe />
    </AuthProvider>,
  )
}

describe('AuthProvider', () => {
  it('bez spremljenog korisnika kreće prazan', () => {
    renderProvider()
    expect(screen.getByText('Korisnik: nitko')).toBeTruthy()
  })

  it('čita spremljenog korisnika iz localStorage', () => {
    localStorage.setItem(STORAGE_KEY, JSON.stringify({ id: 7, username: 'ana_k' }))
    renderProvider()
    expect(screen.getByText('Korisnik: ana_k')).toBeTruthy()
  })

  it('pokvaren zapis u localStorage ne ruši aplikaciju', () => {
    localStorage.setItem(STORAGE_KEY, '{nije json')
    renderProvider()
    expect(screen.getByText('Korisnik: nitko')).toBeTruthy()
  })

  it('prijava sprema korisnika, odjava ga briše', () => {
    renderProvider()

    fireEvent.click(screen.getByRole('button', { name: 'Prijavi' }))
    expect(screen.getByText('Korisnik: ana_k')).toBeTruthy()
    expect(JSON.parse(localStorage.getItem(STORAGE_KEY))).toEqual({ id: 7, username: 'ana_k' })

    fireEvent.click(screen.getByRole('button', { name: 'Odjavi' }))
    expect(screen.getByText('Korisnik: nitko')).toBeTruthy()
    expect(localStorage.getItem(STORAGE_KEY)).toBeNull()
  })

  it('korisnik ostaje prijavljen i ako spremanje ne uspije', () => {
    vi.spyOn(Storage.prototype, 'setItem').mockImplementation(() => {
      throw new Error('spremnik je pun')
    })
    renderProvider()

    fireEvent.click(screen.getByRole('button', { name: 'Prijavi' }))
    expect(screen.getByText('Korisnik: ana_k')).toBeTruthy()
  })

  it('odjava radi i ako brisanje ne uspije', () => {
    vi.spyOn(Storage.prototype, 'removeItem').mockImplementation(() => {
      throw new Error('nema pristupa')
    })
    renderProvider()

    fireEvent.click(screen.getByRole('button', { name: 'Prijavi' }))
    fireEvent.click(screen.getByRole('button', { name: 'Odjavi' }))
    expect(screen.getByText('Korisnik: nitko')).toBeTruthy()
  })
})

describe('useAuth', () => {
  it('izvan AuthProvidera baca grešku', () => {
    vi.spyOn(console, 'error').mockImplementation(() => {})
    expect(() => render(<Probe />)).toThrow('useAuth se mora koristiti unutar AuthProvider')
  })
})
