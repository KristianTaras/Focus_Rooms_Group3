import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import NewRoomPage from './NewRoomPage'

vi.mock('../components/rooms/RoomScheduleForm', () => ({ default: () => <p>Obrazac nove sobe</p> }))

afterEach(cleanup)

describe('NewRoomPage', () => {
  it('prikazuje naslov i obrazac za novu sobu', () => {
    render(<NewRoomPage />)

    expect(screen.getByText('Nova fokusna soba')).toBeTruthy()
    expect(screen.getByText('Obrazac nove sobe')).toBeTruthy()
  })
})
