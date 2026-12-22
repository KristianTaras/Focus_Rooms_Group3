import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import SubjectSelect from './SubjectSelect'

afterEach(cleanup)

describe('SubjectSelect', () => {
  it('prikazuje sve predmete i broj odabranih', () => {
    render(<SubjectSelect selectedIds={[1, 3]} onChange={vi.fn()} />)

    expect(screen.getByLabelText('Matematika 1').checked).toBe(true)
    expect(screen.getByLabelText('Programiranje').checked).toBe(true)
    expect(screen.getByLabelText('Baze podataka').checked).toBe(false)
    expect(screen.getByText('Odabrano: 2')).toBeTruthy()
  })

  it('pretraga sužava popis', () => {
    render(<SubjectSelect selectedIds={[]} onChange={vi.fn()} />)

    fireEvent.change(screen.getByLabelText('Predmeti interesa'), { target: { value: 'baze' } })

    expect(screen.getByLabelText('Baze podataka')).toBeTruthy()
    expect(screen.queryByLabelText('Programiranje')).toBeNull()
  })

  it('javlja kad nema pogotka', () => {
    render(<SubjectSelect selectedIds={[]} onChange={vi.fn()} />)

    fireEvent.change(screen.getByLabelText('Predmeti interesa'), { target: { value: 'kemija' } })

    expect(screen.getByText('Nema predmeta za „kemija”')).toBeTruthy()
  })

  it('klik dodaje predmet u odabir', () => {
    const onChange = vi.fn()
    render(<SubjectSelect selectedIds={[1]} onChange={onChange} />)

    fireEvent.click(screen.getByLabelText('Baze podataka'))

    expect(onChange).toHaveBeenCalledWith([1, 6])
  })

  it('ponovni klik miče predmet iz odabira', () => {
    const onChange = vi.fn()
    render(<SubjectSelect selectedIds={[1, 6]} onChange={onChange} />)

    fireEvent.click(screen.getByLabelText('Matematika 1'))

    expect(onChange).toHaveBeenCalledWith([6])
  })

  it('prikazuje grešku kad je proslijeđena', () => {
    render(<SubjectSelect selectedIds={[]} onChange={vi.fn()} error="Odaberi barem jedan predmet" />)

    expect(screen.getByText('Odaberi barem jedan predmet')).toBeTruthy()
  })
})
