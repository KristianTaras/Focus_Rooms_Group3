import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, fireEvent, render, screen } from '@testing-library/react'
import RoomChat from './RoomChat'

afterEach(cleanup)

const poruke = [
  { id: 1, senderId: 7, senderUsername: 'ana_k', content: 'Bok svima', sentAt: new Date('2026-05-10T18:05:00').getTime() },
  { id: 2, senderId: 9, senderUsername: 'ivan_p', content: 'Bok Ana', sentAt: new Date('2026-05-10T18:06:00').getTime() },
]

describe('RoomChat', () => {
  it('prazan chat poziva na prvu poruku', () => {
    render(<RoomChat messages={[]} currentUserId={7} onSend={vi.fn()} />)

    expect(screen.getByText('Još nema poruka. Pozdravi ostale!')).toBeTruthy()
  })

  it('prikazuje poruke s vremenom, a ime samo za tuđe', () => {
    render(<RoomChat messages={poruke} currentUserId={7} onSend={vi.fn()} />)

    expect(screen.getByText('Bok svima')).toBeTruthy()
    expect(screen.getByText('18:05')).toBeTruthy()
    expect(screen.getByText('ivan_p')).toBeTruthy()
    expect(screen.queryByText('ana_k')).toBeNull()
  })

  it('gumb je onemogućen dok se ništa ne upiše', () => {
    render(<RoomChat messages={[]} currentUserId={7} onSend={vi.fn()} />)

    expect(screen.getByRole('button', { name: 'Pošalji' }).disabled).toBe(true)

    fireEvent.change(screen.getByLabelText('Poruka'), { target: { value: '   ' } })
    expect(screen.getByRole('button', { name: 'Pošalji' }).disabled).toBe(true)

    fireEvent.change(screen.getByLabelText('Poruka'), { target: { value: 'Bok' } })
    expect(screen.getByRole('button', { name: 'Pošalji' }).disabled).toBe(false)
  })

  it('slanje poruke briše polje kad je uspješno', () => {
    const onSend = vi.fn().mockReturnValue(true)
    render(<RoomChat messages={[]} currentUserId={7} onSend={onSend} />)

    fireEvent.change(screen.getByLabelText('Poruka'), { target: { value: '  Bok svima  ' } })
    fireEvent.click(screen.getByRole('button', { name: 'Pošalji' }))

    expect(onSend).toHaveBeenCalledWith('Bok svima')
    expect(screen.getByLabelText('Poruka').value).toBe('')
  })

  it('kad slanje ne uspije poruka ostaje u polju', () => {
    const onSend = vi.fn().mockReturnValue(false)
    render(<RoomChat messages={[]} currentUserId={7} onSend={onSend} />)

    fireEvent.change(screen.getByLabelText('Poruka'), { target: { value: 'Bok' } })
    fireEvent.click(screen.getByRole('button', { name: 'Pošalji' }))

    expect(screen.getByLabelText('Poruka').value).toBe('Bok')
  })

  it('prazna poruka se ne šalje', () => {
    const onSend = vi.fn()
    const { container } = render(<RoomChat messages={[]} currentUserId={7} onSend={onSend} />)

    fireEvent.submit(container.querySelector('form'))

    expect(onSend).not.toHaveBeenCalled()
  })

  it('poznate greške prevodi na hrvatski', () => {
    render(<RoomChat messages={[]} currentUserId={7} onSend={vi.fn()} error="Message is empty" />)
    expect(screen.getByText('Poruka je prazna.')).toBeTruthy()

    cleanup()
    render(<RoomChat messages={[]} currentUserId={7} onSend={vi.fn()} error="Room is not active" />)
    expect(screen.getByText('Soba više nije aktivna.')).toBeTruthy()
  })

  it('nepoznatu grešku prikazuje kakva jest', () => {
    render(<RoomChat messages={[]} currentUserId={7} onSend={vi.fn()} error="Veza je prekinuta" />)

    expect(screen.getByText('Veza je prekinuta')).toBeTruthy()
  })
})
