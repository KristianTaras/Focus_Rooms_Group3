import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import ShareNote from './ShareNote'
import { shareNote } from '../../api/noteApi'

vi.mock('../../api/noteApi', () => ({ shareNote: vi.fn() }))

afterEach(() => {
  cleanup()
  vi.resetAllMocks()
})

const sudionici = [
  { userId: 9, username: 'ivan_p' },
  { userId: 12, username: 'marko_b' },
]

function renderShareNote(participants = sudionici) {
  render(<ShareNote userId={7} roomId={11} participants={participants} />)
}

describe('ShareNote', () => {
  it('bez drugih sudionika javlja da nema s kim dijeliti', () => {
    renderShareNote([])

    expect(screen.getByText('U sobi nema drugih sudionika s kojima bi podijelio bilješke.')).toBeTruthy()
  })

  it('gumb je onemogućen dok nitko nije odabran', () => {
    renderShareNote()

    expect(screen.getByRole('button', { name: 'Podijeli' }).disabled).toBe(true)
  })

  it('odabir i poništavanje odabira sudionika', () => {
    renderShareNote()

    fireEvent.click(screen.getByLabelText('ivan_p'))
    expect(screen.getByRole('button', { name: 'Podijeli' }).disabled).toBe(false)

    fireEvent.click(screen.getByLabelText('ivan_p'))
    expect(screen.getByRole('button', { name: 'Podijeli' }).disabled).toBe(true)
  })

  it('dijeli bilješku odabranima u odabranom formatu', async () => {
    shareNote.mockResolvedValue({ shared: 2 })
    renderShareNote()

    fireEvent.click(screen.getByLabelText('ivan_p'))
    fireEvent.click(screen.getByLabelText('marko_b'))
    fireEvent.change(screen.getByLabelText('Format'), { target: { value: 'pdf' } })
    fireEvent.click(screen.getByRole('button', { name: 'Podijeli' }))

    expect(await screen.findByText('Podijeljeno (2)')).toBeTruthy()
    expect(shareNote).toHaveBeenCalledWith(7, 11, [9, 12], 'pdf')
  })

  it('nakon dijeljenja briše odabir', async () => {
    shareNote.mockResolvedValue({ shared: 1 })
    renderShareNote()

    fireEvent.click(screen.getByLabelText('ivan_p'))
    fireEvent.click(screen.getByRole('button', { name: 'Podijeli' }))

    await screen.findByText('Podijeljeno (1)')
    expect(screen.getByLabelText('ivan_p').checked).toBe(false)
  })

  it('prikazuje grešku kad dijeljenje ne uspije', async () => {
    shareNote.mockRejectedValue(new Error('Bilješke možeš podijeliti samo sa sudionicima sobe'))
    renderShareNote()

    fireEvent.click(screen.getByLabelText('ivan_p'))
    fireEvent.click(screen.getByRole('button', { name: 'Podijeli' }))

    expect(await screen.findByRole('alert')).toBeTruthy()
    expect(screen.getByText('Bilješke možeš podijeliti samo sa sudionicima sobe')).toBeTruthy()
  })

  it('zadani format je txt', async () => {
    shareNote.mockResolvedValue({ shared: 1 })
    renderShareNote()

    fireEvent.click(screen.getByLabelText('ivan_p'))
    fireEvent.click(screen.getByRole('button', { name: 'Podijeli' }))

    await screen.findByText('Podijeljeno (1)')
    expect(shareNote).toHaveBeenCalledWith(7, 11, [9], 'txt')
  })

  it('novi odabir miče prethodnu poruku', async () => {
    shareNote.mockResolvedValue({ shared: 1 })
    renderShareNote()

    fireEvent.click(screen.getByLabelText('ivan_p'))
    fireEvent.click(screen.getByRole('button', { name: 'Podijeli' }))
    await screen.findByText('Podijeljeno (1)')

    fireEvent.click(screen.getByLabelText('marko_b'))
    expect(screen.queryByText('Podijeljeno (1)')).toBeNull()
  })
})
