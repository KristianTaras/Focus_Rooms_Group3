import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react'
import VisibilityToggle from './VisibilityToggle'
import { getVisibility, setVisibility } from '../../api/settingsApi'

vi.mock('../../api/settingsApi', () => ({
  getVisibility: vi.fn(),
  setVisibility: vi.fn(),
}))

afterEach(() => {
  cleanup()
  vi.resetAllMocks()
})

describe('VisibilityToggle', () => {
  it('prikazuje javni profil kad je tako spremljeno', async () => {
    getVisibility.mockResolvedValue({ visibility: 'PUBLIC' })
    render(<VisibilityToggle userId={7} />)

    expect(await screen.findByText('Javni profil')).toBeTruthy()
    expect(screen.getByRole('switch').checked).toBe(true)
    expect(screen.getByText('Drugi korisnici te mogu pronaći i vidjeti tvoje podatke.')).toBeTruthy()
  })

  it('prikazuje privatni profil kad je tako spremljeno', async () => {
    getVisibility.mockResolvedValue({ visibility: 'PRIVATE' })
    render(<VisibilityToggle userId={7} />)

    expect(await screen.findByText('Privatni profil')).toBeTruthy()
    expect(screen.getByRole('switch').checked).toBe(false)
  })

  it('dok se postavka učitava prekidač je onemogućen', () => {
    getVisibility.mockReturnValue(new Promise(() => {}))
    render(<VisibilityToggle userId={7} />)

    expect(screen.getByRole('switch').disabled).toBe(true)
  })

  it('uključivanje sprema javni profil', async () => {
    getVisibility.mockResolvedValue({ visibility: 'PRIVATE' })
    setVisibility.mockResolvedValue({ visibility: 'PUBLIC' })
    render(<VisibilityToggle userId={7} />)
    await screen.findByText('Privatni profil')

    fireEvent.click(screen.getByRole('switch'))

    expect(await screen.findByText('Javni profil')).toBeTruthy()
    expect(setVisibility).toHaveBeenCalledWith(7, 'PUBLIC')
  })

  it('isključivanje sprema privatni profil', async () => {
    getVisibility.mockResolvedValue({ visibility: 'PUBLIC' })
    setVisibility.mockResolvedValue({ visibility: 'PRIVATE' })
    render(<VisibilityToggle userId={7} />)
    await screen.findByText('Javni profil')

    fireEvent.click(screen.getByRole('switch'))

    expect(await screen.findByText('Privatni profil')).toBeTruthy()
    expect(setVisibility).toHaveBeenCalledWith(7, 'PRIVATE')
  })

  it('kad spremanje ne uspije vraća staru vrijednost i javlja grešku', async () => {
    getVisibility.mockResolvedValue({ visibility: 'PRIVATE' })
    setVisibility.mockRejectedValue(new Error('Postavka nije spremljena, pokušaj ponovo'))
    render(<VisibilityToggle userId={7} />)
    await screen.findByText('Privatni profil')

    fireEvent.click(screen.getByRole('switch'))

    expect(await screen.findByRole('alert')).toBeTruthy()
    await waitFor(() => expect(screen.getByRole('switch').checked).toBe(false))
  })

  it('javlja grešku kad se postavka ne može učitati', async () => {
    getVisibility.mockRejectedValue(new Error('Korisnik ne postoji, prijavi se ponovo'))
    render(<VisibilityToggle userId={7} />)

    expect(await screen.findByText('Korisnik ne postoji, prijavi se ponovo')).toBeTruthy()
  })
})
