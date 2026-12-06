import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import PasswordForm from './PasswordForm'

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

function fill(label, value) {
  fireEvent.change(screen.getByLabelText(label), { target: { value } })
}

function fillForm(current, next, confirm) {
  fill('Trenutna lozinka', current)
  fill('Nova lozinka (8–20 znakova)', next)
  fill('Ponovi novu lozinku', confirm)
  fireEvent.click(screen.getByRole('button', { name: 'Promijeni lozinku' }))
}

describe('PasswordForm', () => {
  it('ne šalje zahtjev ako se lozinke ne podudaraju', () => {
    globalThis.fetch = vi.fn()
    render(<PasswordForm userId={7} />)

    fillForm('Sunflower#482', 'Maple!Leaf93', 'Different!1')

    expect(screen.getByText('Lozinke se ne podudaraju')).toBeTruthy()
    expect(globalThis.fetch).not.toHaveBeenCalled()
  })

  it('prikazuje grešku servera za krivu trenutnu lozinku', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({
      ok: false, status: 400, json: () => Promise.resolve({ error: 'Current password is incorrect' }),
    })
    render(<PasswordForm userId={7} />)

    fillForm('Wrong!Pass1', 'Maple!Leaf93', 'Maple!Leaf93')

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Trenutna lozinka nije točna'))
  })

  it('uspješna promjena prikazuje potvrdu', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue({ ok: true, status: 204 })
    render(<PasswordForm userId={7} />)

    fillForm('Sunflower#482', 'Maple!Leaf93', 'Maple!Leaf93')

    await waitFor(() => expect(screen.getByText('Lozinka promijenjena')).toBeTruthy())
    const [url, options] = globalThis.fetch.mock.calls[0]
    expect(url).toBe('/api/users/7/password')
    expect(JSON.parse(options.body)).toEqual({ currentPassword: 'Sunflower#482', newPassword: 'Maple!Leaf93' })
  })
})
