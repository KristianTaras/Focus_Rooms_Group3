import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import ConfirmPasswordDialog from './ConfirmPasswordDialog'

afterEach(cleanup)

function renderDialog(props = {}) {
  const handlers = { onConfirm: vi.fn().mockResolvedValue(), onCancel: vi.fn() }
  render(<ConfirmPasswordDialog open title="Izbrisati račun?" description="Opis" confirmLabel="Izbriši"
    {...handlers} {...props} />)
  return handlers
}

describe('ConfirmPasswordDialog', () => {
  it('ne prikazuje se kad je zatvoren', () => {
    render(<ConfirmPasswordDialog open={false} title="x" onConfirm={() => {}} onCancel={() => {}} />)
    expect(screen.queryByRole('dialog')).toBeNull()
  })

  it('bez lozinke ne potvrđuje radnju', () => {
    const { onConfirm } = renderDialog()

    fireEvent.click(screen.getByRole('button', { name: 'Izbriši' }))

    expect(screen.getByRole('alert').textContent).toBe('Unesi lozinku')
    expect(onConfirm).not.toHaveBeenCalled()
  })

  it('šalje unesenu lozinku', async () => {
    const { onConfirm } = renderDialog()

    fireEvent.change(screen.getByLabelText('Lozinka'), { target: { value: 'Sunflower#482' } })
    fireEvent.click(screen.getByRole('button', { name: 'Izbriši' }))

    await waitFor(() => expect(onConfirm).toHaveBeenCalledWith('Sunflower#482'))
  })

  it('prikazuje grešku ako je lozinka kriva', async () => {
    renderDialog({ onConfirm: vi.fn().mockRejectedValue(new Error('Lozinka nije točna')) })

    fireEvent.change(screen.getByLabelText('Lozinka'), { target: { value: 'Wrong!1' } })
    fireEvent.click(screen.getByRole('button', { name: 'Izbriši' }))

    await waitFor(() => expect(screen.getByRole('alert').textContent).toBe('Lozinka nije točna'))
  })

  it('Odustani i Escape zatvaraju dijalog', () => {
    const { onCancel } = renderDialog()

    fireEvent.click(screen.getByRole('button', { name: 'Odustani' }))
    fireEvent.keyDown(window, { key: 'Escape' })

    expect(onCancel).toHaveBeenCalledTimes(2)
  })
})
