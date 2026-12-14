import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import LoginForm from './LoginForm'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

describe('LoginForm – deaktivirani račun (G3FR-363)', () => {
  it('nudi reaktivaciju i nakon nje prijavljuje korisnika', async () => {
    const user = { id: 7, username: 'emma_w', email: 'emma@example.com' }
    globalThis.fetch = vi.fn()
      .mockResolvedValueOnce({ ok: false, status: 403, json: () => Promise.resolve({ error: 'Account is deactivated' }) })
      .mockResolvedValueOnce({ ok: true, status: 200, json: () => Promise.resolve(user) })
    const onSuccess = vi.fn()
    render(<LoginForm onSuccess={onSuccess} />)

    fireEvent.change(screen.getByLabelText('Email'), { target: { value: 'emma@example.com' } })
    fireEvent.change(screen.getByLabelText('Lozinka'), { target: { value: 'Sunflower#482' } })
    fireEvent.click(screen.getByRole('button', { name: 'Prijava' }))

    fireEvent.click(await screen.findByRole('button', { name: 'Reaktiviraj račun' }))

    await waitFor(() => expect(onSuccess).toHaveBeenCalledWith(user))
    const [url, options] = globalThis.fetch.mock.calls[1]
    expect(url).toBe('/api/auth/reactivate')
    expect(JSON.parse(options.body)).toEqual({ email: 'emma@example.com', password: 'Sunflower#482' })
  })
})
