import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import ParticipantList from './ParticipantList'

vi.mock('../friends/AddFriendButton', () => ({
  default: ({ otherUserId }) => <button type="button">Dodaj {otherUserId}</button>,
}))

afterEach(cleanup)

const sudionici = [
  { userId: 7, username: 'ana_k' },
  { userId: 9, username: 'ivan_p' },
]

describe('ParticipantList', () => {
  it('prazna soba prikazuje poruku', () => {
    render(<ParticipantList participants={[]} currentUserId={7} />)

    expect(screen.getByText('Još nitko nije u sobi.')).toBeTruthy()
    expect(screen.getByText('0')).toBeTruthy()
  })

  it('prikazuje sudionike, broj i inicijale', () => {
    render(<ParticipantList participants={sudionici} currentUserId={7} />)

    expect(screen.getByText('2')).toBeTruthy()
    expect(screen.getByText('ana_k')).toBeTruthy()
    expect(screen.getByText('ivan_p')).toBeTruthy()
    expect(screen.getByText('AN')).toBeTruthy()
    expect(screen.getByText('IV')).toBeTruthy()
  })

  it('sebe označava s "(ti)" i ne nudi dodavanje u prijatelje', () => {
    render(<ParticipantList participants={sudionici} currentUserId={7} />)

    expect(screen.getByText('(ti)')).toBeTruthy()
    expect(screen.queryByRole('button', { name: 'Dodaj 7' })).toBeNull()
    expect(screen.getByRole('button', { name: 'Dodaj 9' })).toBeTruthy()
  })

  it('bez prijavljenog korisnika ne prikazuje gumb za prijateljstvo', () => {
    render(<ParticipantList participants={sudionici} currentUserId={null} />)

    expect(screen.queryByRole('button', { name: /Dodaj/ })).toBeNull()
  })
})
