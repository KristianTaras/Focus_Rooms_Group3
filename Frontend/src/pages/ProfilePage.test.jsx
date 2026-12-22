import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import ProfilePage from './ProfilePage'

vi.mock('../components/profile/ProfileForm', () => ({ default: () => <p>Obrazac profila</p> }))

afterEach(cleanup)

describe('ProfilePage', () => {
  it('prikazuje naslov i obrazac profila', () => {
    render(<ProfilePage />)

    expect(screen.getByText('Moj profil')).toBeTruthy()
    expect(screen.getByText('Obrazac profila')).toBeTruthy()
  })
})
