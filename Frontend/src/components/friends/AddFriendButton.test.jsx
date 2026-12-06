import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import AddFriendButton from './AddFriendButton'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

function mockRelation(relation) {
  globalThis.fetch = vi.fn().mockResolvedValueOnce({
    ok: true, status: 200, json: () => Promise.resolve({ relation }),
  })
}

describe('AddFriendButton', () => {
  it('bez veze prikazuje gumb Dodaj prijatelja', async () => {
    mockRelation('NONE')
    render(<AddFriendButton userId={7} otherUserId={8} />)

    expect(await screen.findByRole('button', { name: 'Dodaj prijatelja' })).toBeTruthy()
  })

  it('klik šalje zahtjev i mijenja stanje u Zahtjev poslan', async () => {
    mockRelation('NONE')
    render(<AddFriendButton userId={7} otherUserId={8} />)
    const button = await screen.findByRole('button', { name: 'Dodaj prijatelja' })
    globalThis.fetch.mockResolvedValueOnce({ ok: true, status: 201, json: () => Promise.resolve({ id: 1 }) })

    fireEvent.click(button)

    expect(await screen.findByText('Zahtjev poslan')).toBeTruthy()
    const [url, options] = globalThis.fetch.mock.calls[1]
    expect(url).toBe('/api/users/7/friend-requests')
    expect(JSON.parse(options.body)).toEqual({ addresseeId: 8 })
  })

  it('prijatelji ne vide gumb', async () => {
    mockRelation('FRIENDS')
    render(<AddFriendButton userId={7} otherUserId={8} />)

    expect(await screen.findByText('Prijatelji')).toBeTruthy()
    expect(screen.queryByRole('button')).toBeNull()
  })

  it('greška servera se prikazuje', async () => {
    mockRelation('NONE')
    render(<AddFriendButton userId={7} otherUserId={8} />)
    const button = await screen.findByRole('button', { name: 'Dodaj prijatelja' })
    globalThis.fetch.mockResolvedValueOnce({
      ok: false, status: 409, json: () => Promise.resolve({ error: 'This user has already sent you a friend request' }),
    })

    fireEvent.click(button)

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Ovaj korisnik ti je već poslao zahtjev'))
  })
})
