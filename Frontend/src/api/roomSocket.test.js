import { afterEach, describe, expect, it } from 'vitest'
import { createRoomClient } from './roomSocket'

const originalLocation = window.location

afterEach(() => {
  Object.defineProperty(window, 'location', { value: originalLocation, writable: true, configurable: true })
})

function setLocation(protocol, host) {
  Object.defineProperty(window, 'location', {
    value: { protocol, host },
    writable: true,
    configurable: true,
  })
}

describe('createRoomClient', () => {
  it('na http koristi ws adresu i šalje userId u zaglavlju', () => {
    setLocation('http:', 'localhost:5173')

    const client = createRoomClient(7)

    expect(client.brokerURL).toBe('ws://localhost:5173/ws')
    expect(client.connectHeaders).toEqual({ userId: '7' })
    expect(client.reconnectDelay).toBe(3000)
  })

  it('na https koristi wss adresu', () => {
    setLocation('https:', 'focusrooms.hr')

    expect(createRoomClient(9).brokerURL).toBe('wss://focusrooms.hr/ws')
  })
})
