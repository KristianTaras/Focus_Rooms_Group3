import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import ProfileForm from './ProfileForm'
import { STUDY_PROGRAMS } from '../../validation/profileValidation'

beforeEach(() => {
  vi.spyOn(console, 'log').mockImplementation(() => {})
})

afterEach(() => {
  cleanup()
  vi.restoreAllMocks()
})

function fillProfile() {
  fireEvent.change(screen.getByLabelText('Ime'), { target: { value: 'Ana' } })
  fireEvent.change(screen.getByLabelText('Prezime'), { target: { value: 'Kovač' } })
  fireEvent.change(screen.getByLabelText('Studij'), { target: { value: STUDY_PROGRAMS[0] } })
  fireEvent.change(screen.getByLabelText('Godina studija (1–5)'), { target: { value: '3' } })
  fireEvent.click(screen.getByLabelText('Baze podataka'))
}

describe('ProfileForm', () => {
  it('prikazuje sva polja i zadani naziv gumba', () => {
    render(<ProfileForm />)

    expect(screen.getByLabelText('Ime')).toBeTruthy()
    expect(screen.getByLabelText('Prezime')).toBeTruthy()
    expect(screen.getByLabelText('Studij')).toBeTruthy()
    expect(screen.getByLabelText('Godina studija (1–5)')).toBeTruthy()
    expect(screen.getByRole('button', { name: 'Spremi profil' })).toBeTruthy()
  })

  it('može dobiti drugi naziv gumba', () => {
    render(<ProfileForm submitLabel="Završi registraciju" />)

    expect(screen.getByRole('button', { name: 'Završi registraciju' })).toBeTruthy()
  })

  it('prazan obrazac prikazuje greške i ne sprema', () => {
    const onSaved = vi.fn()
    render(<ProfileForm onSaved={onSaved} />)

    fireEvent.click(screen.getByRole('button', { name: 'Spremi profil' }))

    expect(screen.getByText('Ime je obavezno (najmanje 2 znaka)')).toBeTruthy()
    expect(screen.getByText('Prezime je obavezno (najmanje 2 znaka)')).toBeTruthy()
    // "Odaberi studij" je i prva stavka padajućeg izbornika, pa gledamo poruku greške
    expect(screen.getAllByText('Odaberi studij').some((el) => el.className === 'field-error')).toBe(true)
    expect(screen.getByText('Odaberi barem jedan predmet')).toBeTruthy()
    expect(onSaved).not.toHaveBeenCalled()
  })

  it('ispravan obrazac sprema profil i javlja uspjeh', async () => {
    const onSaved = vi.fn()
    render(<ProfileForm onSaved={onSaved} />)

    fillProfile()
    fireEvent.click(screen.getByRole('button', { name: 'Spremi profil' }))

    expect(await screen.findByText('Profil spremljen')).toBeTruthy()
    expect(onSaved).toHaveBeenCalledWith({
      firstName: 'Ana',
      lastName: 'Kovač',
      studyProgram: STUDY_PROGRAMS[0],
      studyYear: 3,
      subjectIds: [6],
    })
  })

  it('radi i bez funkcije onSaved', async () => {
    render(<ProfileForm />)

    fillProfile()
    fireEvent.click(screen.getByRole('button', { name: 'Spremi profil' }))

    expect(await screen.findByText('Profil spremljen')).toBeTruthy()
  })

  it('nova izmjena miče poruku o spremanju', async () => {
    render(<ProfileForm />)

    fillProfile()
    fireEvent.click(screen.getByRole('button', { name: 'Spremi profil' }))
    await screen.findByText('Profil spremljen')

    fireEvent.change(screen.getByLabelText('Ime'), { target: { value: 'Ivana' } })
    expect(screen.queryByText('Profil spremljen')).toBeNull()
  })

  it('odabir predmeta prolazi kroz obrazac', () => {
    render(<ProfileForm />)

    fireEvent.click(screen.getByLabelText('Baze podataka'))
    expect(screen.getByText('Odabrano: 1')).toBeTruthy()

    fireEvent.click(screen.getByLabelText('Baze podataka'))
    expect(screen.getByText('Odabrano: 0')).toBeTruthy()
  })
})
