import { afterEach, describe, expect, it, vi } from 'vitest'
import { renderHook } from '@testing-library/react'
import { useFriendNotifications } from './useFriendNotifications'
import { createRoomClient } from '../api/roomSocket'

vi.mock('../api/roomSocket', () => ({ createRoomClient: vi.fn() }))

afterEach(() => {
  vi.resetAllMocks()
})

function fakeClient() {
  const subscriptions = {}
  const client = {
    subscriptions,
    subscribe(destination, handler) {
      subscriptions[destination] = handler
    },
    activate() {
      client.onConnect?.()
    },
    deactivate: vi.fn(),
    send(destination, body) {
      subscriptions[destination]({ body })
    },
  }
  return client
}

describe('useFriendNotifications', () => {
  it('bez korisnika se ne spaja', () => {
    renderHook(() => useFriendNotifications(null, vi.fn()))

    expect(createRoomClient).not.toHaveBeenCalled()
  })

  it('prosljeđuje obavijest pozivatelju', () => {
    const client = fakeClient()
    createRoomClient.mockReturnValue(client)
    const onNotification = vi.fn()

    renderHook(() => useFriendNotifications(7, onNotification))
    client.send('/topic/users/7/notifications', JSON.stringify({ type: 'FRIEND_REQUEST' }))

    expect(createRoomClient).toHaveBeenCalledWith(7)
    expect(onNotification).toHaveBeenCalledWith({ type: 'FRIEND_REQUEST' })
  })

  it('neispravnu poruku preskače bez rušenja', () => {
    const client = fakeClient()
    createRoomClient.mockReturnValue(client)
    const onNotification = vi.fn()

    renderHook(() => useFriendNotifications(7, onNotification))

    expect(() => client.send('/topic/users/7/notifications', '{nije json')).not.toThrow()
    expect(onNotification).not.toHaveBeenCalled()
  })

  it('koristi najnoviju funkciju za obradu', () => {
    const client = fakeClient()
    createRoomClient.mockReturnValue(client)
    const prvi = vi.fn()
    const drugi = vi.fn()

    const { rerender } = renderHook(({ handler }) => useFriendNotifications(7, handler), {
      initialProps: { handler: prvi },
    })
    rerender({ handler: drugi })

    client.send('/topic/users/7/notifications', JSON.stringify({ type: 'FRIEND_ACCEPTED' }))

    expect(prvi).not.toHaveBeenCalled()
    expect(drugi).toHaveBeenCalled()
  })

  it('zatvara vezu kad se komponenta makne', () => {
    const client = fakeClient()
    createRoomClient.mockReturnValue(client)

    const { unmount } = renderHook(() => useFriendNotifications(7, vi.fn()))
    unmount()

    expect(client.deactivate).toHaveBeenCalled()
  })
})
