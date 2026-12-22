import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { AuthContext } from '../context/authContext'
import SettingsPage from './SettingsPage'

vi.mock('../components/settings/AvatarUpload', () => ({
  default: ({ userId, username }) => <p>Slika profila {userId} {username}</p>,
}))
vi.mock('../components/settings/VisibilityToggle', () => ({
  default: ({ userId }) => <p>Vidljivost {userId}</p>,
}))
vi.mock('../components/settings/PasswordForm', () => ({
  default: ({ userId }) => <p>Lozinka {userId}</p>,
}))
vi.mock('../components/account/AccountSection', () => ({
  default: ({ userId }) => <p>Račun {userId}</p>,
}))

afterEach(cleanup)

describe('SettingsPage', () => {
  it('prikazuje sve dijelove postavki i prosljeđuje korisnika', () => {
    render(
      <AuthContext.Provider value={{ user: { id: 7, username: 'ana_k' }, login: vi.fn(), logout: vi.fn() }}>
        <SettingsPage />
      </AuthContext.Provider>,
    )

    expect(screen.getByText('Postavke')).toBeTruthy()
    expect(screen.getByText('Slika profila 7 ana_k')).toBeTruthy()
    expect(screen.getByText('Vidljivost 7')).toBeTruthy()
    expect(screen.getByText('Lozinka 7')).toBeTruthy()
    expect(screen.getByText('Račun 7')).toBeTruthy()
  })
})
