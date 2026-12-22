import { afterEach, describe, expect, it, vi } from 'vitest'
import { act, renderHook } from '@testing-library/react'
import { useRoomPresence } from './useRoomPresence'
import { createRoomClient } from '../api/roomSocket'

vi.mock('../api/roomSocket', () => ({ createRoomClient: vi.fn() }))

afterEach(() => {
  vi.resetAllMocks()
})

// Lažni STOMP klijent: pamti pretplate i poslane poruke umjesto prave veze
function fakeClient() {
  const subscriptions = {}
  const published = []

  const client = {
    connected: false,
    published,
    subscriptions,
    subscribe(destination, handler) {
      subscriptions[destination] = handler
    },
    publish(frame) {
      published.push(frame)
    },
    activate() {
      client.connected = true
      client.onConnect?.()
    },
    deactivate: vi.fn(() => {
      client.connected = false
    }),
    // pomoćne metode za testove
    send(destination, message) {
      subscriptions[destination]({ body: JSON.stringify(message) })
    },
  }
  return client
}

function setup(roomId = 11, userId = 7) {
  const client = fakeClient()
  createRoomClient.mockReturnValue(client)
  const view = renderHook(() => useRoomPresence(roomId, userId))
  return { client, ...view }
}

const SOBA = '/topic/rooms/11'
const MENI = '/topic/users/7/rooms/11'
const GRESKE = '/topic/users/7/errors'

describe('useRoomPresence', () => {
  it('na početku je u stanju spajanja i javlja ulazak u sobu', () => {
    const { client, result } = setup()

    expect(createRoomClient).toHaveBeenCalledWith(7)
    expect(result.current.status).toBe('connecting')
    expect(client.published.at(-1).destination).toBe('/app/rooms/11/join')
  })

  it('PRESENCE postavlja sudionike i stanje "joined"', () => {
    const { client, result } = setup()

    act(() => {
      client.send(SOBA, { type: 'PRESENCE', participants: [{ userId: 7, username: 'ana_k' }] })
    })

    expect(result.current.status).toBe('joined')
    expect(result.current.participants).toEqual([{ userId: 7, username: 'ana_k' }])
  })

  it('pamti sve koji su bili u sobi, i kad izađu', () => {
    const { client, result } = setup()

    act(() => {
      client.send(SOBA, {
        type: 'PRESENCE',
        participants: [{ userId: 7, username: 'ana_k' }, { userId: 9, username: 'ivan_p' }],
      })
    })
    act(() => {
      client.send(SOBA, { type: 'PRESENCE', participants: [{ userId: 7, username: 'ana_k' }] })
    })

    expect(result.current.participants).toHaveLength(1)
    expect(result.current.attendees.map((p) => p.userId).sort()).toEqual([7, 9])
  })

  it('CHAT dodaje poruku, a istu poruku ne dodaje dvaput', () => {
    const { client, result } = setup()
    const poruka = { type: 'CHAT', id: 1, content: 'Bok', sentAt: '2026-05-10T18:05:00Z' }

    act(() => {
      client.send(SOBA, poruka)
    })
    act(() => {
      client.send(SOBA, poruka)
    })

    expect(result.current.messages).toHaveLength(1)
    expect(result.current.messages[0].sentAt).toBe(Date.parse('2026-05-10T18:05:00Z'))
  })

  it('ROOM_CLOSED zatvara sobu i prekida vezu', () => {
    const { client, result } = setup()
    const kraj = Date.parse('2026-05-10T13:00:00Z')

    act(() => {
      client.send(SOBA, { type: 'ROOM_CLOSED', at: kraj / 1000 })
    })

    expect(result.current.status).toBe('closed')
    expect(result.current.closedAt).toBe(kraj)
    expect(client.deactivate).toHaveBeenCalled()
  })

  it('ROOM_STATE računa vrijeme sobe i traži povijest chata', () => {
    const { client, result } = setup()
    const sada = Date.now()

    act(() => {
      client.send(MENI, {
        type: 'ROOM_STATE',
        serverTime: new Date(sada).toISOString(),
        startTime: new Date(sada).toISOString(),
        endsAt: new Date(sada + 3600000).toISOString(),
      })
    })

    expect(result.current.timing.endsAt - result.current.timing.startsAt).toBe(3600000)
    expect(client.published.at(-1).destination).toBe('/app/rooms/11/history')
  })

  it('CHAT_HISTORY puni popis poruka', () => {
    const { client, result } = setup()

    act(() => {
      client.send(MENI, {
        type: 'CHAT_HISTORY',
        messages: [
          { id: 1, content: 'Bok', sentAt: '2026-05-10T18:05:00Z' },
          { id: 2, content: 'Hej', sentAt: '2026-05-10T18:06:00Z' },
        ],
      })
    })

    expect(result.current.messages).toHaveLength(2)
  })

  it('greška prije ulaska u sobu znači da ulazak nije uspio', () => {
    const { client, result } = setup()

    act(() => {
      client.send(GRESKE, { error: 'Room is private' })
    })

    expect(result.current.status).toBe('error')
    expect(result.current.error).toBe('Room is private')
    expect(client.deactivate).toHaveBeenCalled()
  })

  it('greška nakon ulaska odnosi se na chat', () => {
    const { client, result } = setup()

    act(() => {
      client.send(SOBA, { type: 'PRESENCE', participants: [] })
    })
    act(() => {
      client.send(GRESKE, { error: 'Message is empty' })
    })

    expect(result.current.status).toBe('joined')
    expect(result.current.chatError).toBe('Message is empty')
  })

  it('greška STOMP veze prekida spajanje', () => {
    const { client, result } = setup()

    act(() => {
      client.onStompError({ headers: { message: 'Nema pristupa' } })
    })

    expect(result.current.status).toBe('error')
    expect(result.current.error).toBe('Nema pristupa')
  })

  it('bez poruke u zaglavlju koristi zadani tekst', () => {
    const { client, result } = setup()

    act(() => {
      client.onStompError({ headers: {} })
    })

    expect(result.current.error).toBe('Spajanje nije uspjelo')
  })

  it('sendMessage šalje poruku kad veza radi', () => {
    const { client, result } = setup()

    let poslano
    act(() => {
      poslano = result.current.sendMessage('Bok svima')
    })

    expect(poslano).toBe(true)
    const frame = client.published.at(-1)
    expect(frame.destination).toBe('/app/rooms/11/messages')
    expect(JSON.parse(frame.body)).toEqual({ content: 'Bok svima' })
  })

  it('sendMessage javlja grešku kad veze nema', () => {
    const { client, result } = setup()
    client.connected = false

    let poslano
    act(() => {
      poslano = result.current.sendMessage('Bok')
    })

    expect(poslano).toBe(false)
    expect(result.current.chatError).toBe('Veza je prekinuta, pokušaj ponovno za par sekundi.')
  })

  it('izlazak sa stranice javlja odlazak i zatvara vezu', () => {
    const { client, unmount } = setup()

    unmount()

    expect(client.published.at(-1).destination).toBe('/app/rooms/11/leave')
    expect(client.deactivate).toHaveBeenCalled()
  })

  it('kad veza više ne radi, izlazak se ne javlja', () => {
    const { client, unmount } = setup()
    client.connected = false

    unmount()

    expect(client.published.at(-1).destination).toBe('/app/rooms/11/join')
    expect(client.deactivate).toHaveBeenCalled()
  })
})
