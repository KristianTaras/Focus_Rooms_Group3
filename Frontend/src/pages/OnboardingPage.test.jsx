import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../context/authContext'
import OnboardingPage from './OnboardingPage'

vi.mock('../components/profile/ProfileForm', () => ({
  default: ({ submitLabel, onSaved }) => (
    <button type="button" onClick={onSaved}>{submitLabel}</button>
  ),
}))

afterEach(cleanup)

function renderOnboarding() {
  render(
    <AuthContext.Provider value={{ user: { id: 7, username: 'ana_k' }, login: vi.fn(), logout: vi.fn() }}>
      <MemoryRouter initialEntries={['/dovrsi-profil']}>
        <Routes>
          <Route path="/dovrsi-profil" element={<OnboardingPage />} />
          <Route path="/" element={<p>Početna</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('OnboardingPage', () => {
  it('prikazuje drugi korak i pozdravlja korisnika', () => {
    renderOnboarding()

    expect(screen.getByText('Korak 2 od 2 – Profil i kolegiji')).toBeTruthy()
    expect(screen.getByText('Dovrši profil, ana_k')).toBeTruthy()
  })

  it('nakon spremanja profila vodi na početnu', () => {
    renderOnboarding()

    fireEvent.click(screen.getByRole('button', { name: 'Završi registraciju' }))
    expect(screen.getByText('Početna')).toBeTruthy()
  })

  it('nudi preskakanje na početnu', () => {
    renderOnboarding()

    fireEvent.click(screen.getByRole('link', { name: 'Preskoči za sada' }))
    expect(screen.getByText('Početna')).toBeTruthy()
  })
})
