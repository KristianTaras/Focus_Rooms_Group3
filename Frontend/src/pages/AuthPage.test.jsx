import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import AuthPage from './AuthPage'

vi.mock('../components/auth/LoginForm', () => ({ default: () => <p>Obrazac prijave</p> }))
vi.mock('../components/auth/RegisterForm', () => ({ default: () => <p>Obrazac registracije</p> }))

afterEach(cleanup)

function renderAuthPage() {
  render(<AuthPage onLogin={vi.fn()} onRegistered={vi.fn()} />)
}

describe('AuthPage', () => {
  it('kreće na prijavi', () => {
    renderAuthPage()

    expect(screen.getByText('Dobro došao natrag')).toBeTruthy()
    expect(screen.getByText('Obrazac prijave')).toBeTruthy()
    expect(screen.getByRole('tab', { name: 'Prijava' }).getAttribute('aria-selected')).toBe('true')
  })

  it('prikazuje prednosti aplikacije', () => {
    renderAuthPage()
    expect(screen.getByText('Uči u fokusnim sobama s prijateljima')).toBeTruthy()
    expect(screen.getByText('Prati svoj napredak kroz sesije')).toBeTruthy()
  })

  it('klik na karticu Registracija prikazuje registraciju i korak 1 od 2', () => {
    renderAuthPage()

    fireEvent.click(screen.getByRole('tab', { name: 'Registracija' }))

    expect(screen.getByText('Kreiraj račun')).toBeTruthy()
    expect(screen.getByText('Obrazac registracije')).toBeTruthy()
    expect(screen.getByText('Korak 1 od 2 – Korisnički račun')).toBeTruthy()
  })

  it('donji gumb prebacuje između prijave i registracije', () => {
    renderAuthPage()

    fireEvent.click(screen.getByRole('button', { name: 'Nemaš račun? Registriraj se' }))
    expect(screen.getByText('Obrazac registracije')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: 'Već imaš račun? Prijavi se' }))
    expect(screen.getByText('Obrazac prijave')).toBeTruthy()
  })
})
