import { afterEach, describe, expect, it, vi } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter, Route, Routes } from 'react-router-dom'
import { AuthContext } from '../context/authContext'
import RoomPage from './RoomPage'
import { useRoomPresence } from '../hooks/useRoomPresence'

vi.mock('../hooks/useRoomPresence', () => ({ useRoomPresence: vi.fn() }))
vi.mock('../components/rooms/RoomChat', () => ({ default: () => <p>Chat sobe</p> }))
vi.mock('../components/rooms/ParticipantList', () => ({ default: () => <p>Popis sudionika</p> }))
vi.mock('../components/rooms/RoomCountdown', () => ({ default: () => <p>Odbrojavanje</p> }))
vi.mock('../components/rooms/RoomSummary', () => ({ default: () => <p>Sažetak sobe</p> }))
vi.mock('../components/rooms/RatingModal', () => ({
  default: ({ open }) => (open ? <p>Ocijeni sobu</p> : null),
}))

afterEach(() => {
  cleanup()
  vi.resetAllMocks()
})

const PRAZNO = {
  participants: [],
  status: 'connecting',
  error: null,
  timing: null,
  messages: [],
  chatError: null,
  sendMessage: vi.fn(),
  attendees: [],
  closedAt: null,
}

function renderRoom(state) {
  useRoomPresence.mockReturnValue({ ...PRAZNO, ...state })
  render(
    <AuthContext.Provider value={{ user: { id: 7, username: 'ana_k' }, login: vi.fn(), logout: vi.fn() }}>
      <MemoryRouter initialEntries={['/sobe/11']}>
        <Routes>
          <Route path="/sobe/:roomId" element={<RoomPage />} />
          <Route path="/" element={<p>Početna</p>} />
        </Routes>
      </MemoryRouter>
    </AuthContext.Provider>,
  )
}

describe('RoomPage', () => {
  it('dok se spaja prikazuje poruku i ne nudi povratak', () => {
    renderRoom({ status: 'connecting' })

    expect(screen.getByText('Soba #11')).toBeTruthy()
    expect(screen.getByText('Spajanje na sobu…')).toBeTruthy()
    expect(screen.queryByRole('link', { name: '← Natrag na početnu' })).toBeNull()
  })

  it('poznatu grešku prevodi na hrvatski', () => {
    renderRoom({ status: 'error', error: 'Room is private' })

    expect(screen.getByText('Soba je privatna. Ulaze samo domaćin i njegovi prijatelji.')).toBeTruthy()
    expect(screen.getByRole('link', { name: '← Natrag na početnu' })).toBeTruthy()
  })

  it('nepoznatu grešku prikazuje kakva jest', () => {
    renderRoom({ status: 'error', error: 'Neka druga greška' })

    expect(screen.getByText('Neka druga greška')).toBeTruthy()
  })

  it('u sobi prikazuje chat i sudionike', () => {
    renderRoom({ status: 'joined' })

    expect(screen.getByText('Chat sobe')).toBeTruthy()
    expect(screen.getByText('Popis sudionika')).toBeTruthy()
    expect(screen.queryByText('Odbrojavanje')).toBeNull()
  })

  it('kad zna vrijeme sobe prikazuje odbrojavanje', () => {
    renderRoom({ status: 'joined', timing: { startsAt: 1, endsAt: 2 } })

    expect(screen.getByText('Odbrojavanje')).toBeTruthy()
  })

  it('zatvorena soba prikazuje sažetak i ocjenjivanje', () => {
    renderRoom({ status: 'closed', closedAt: 123 })

    expect(screen.getByText('Sažetak sobe')).toBeTruthy()
    expect(screen.getByText('Ocijeni sobu')).toBeTruthy()
    expect(screen.queryByText('Chat sobe')).toBeNull()
  })
})
