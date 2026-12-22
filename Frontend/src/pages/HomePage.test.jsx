import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { AuthContext } from '../context/authContext'
import HomePage from './HomePage'

afterEach(cleanup)

describe('HomePage', () => {
  it('pozdravlja prijavljenog korisnika', () => {
    render(
      <AuthContext.Provider value={{ user: { id: 7, username: 'ana_k' }, login: vi.fn(), logout: vi.fn() }}>
        <HomePage />
      </AuthContext.Provider>,
    )

    expect(screen.getByText('Pridruži se prijateljima')).toBeTruthy()
    expect(screen.getByText('Bok, ana_k!')).toBeTruthy()
  })
})
