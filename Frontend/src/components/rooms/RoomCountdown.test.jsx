import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { act, cleanup, render, screen } from '@testing-library/react'
import RoomCountdown from './RoomCountdown'

const START = new Date('2026-05-10T12:00:00').getTime()

beforeEach(() => {
  vi.useFakeTimers()
  vi.setSystemTime(START)
})

afterEach(() => {
  cleanup()
  vi.useRealTimers()
})

describe('RoomCountdown', () => {
  it('prikazuje preostale minute i sekunde', () => {
    render(<RoomCountdown startsAt={START} endsAt={START + 25 * 60000} />)

    expect(screen.getByText('Preostalo vrijeme')).toBeTruthy()
    expect(screen.getByText('25:00')).toBeTruthy()
  })

  it('duže od sata prikazuje i sate', () => {
    render(<RoomCountdown startsAt={START} endsAt={START + 65 * 60000} />)

    expect(screen.getByText('1:05:00')).toBeTruthy()
  })

  it('odbrojava svake sekunde', () => {
    render(<RoomCountdown startsAt={START} endsAt={START + 25 * 60000} />)

    act(() => {
      vi.advanceTimersByTime(3000)
    })

    expect(screen.getByText('24:57')).toBeTruthy()
  })

  it('kad vrijeme istekne javlja da se soba zatvara', () => {
    render(<RoomCountdown startsAt={START - 60000} endsAt={START} />)

    expect(screen.getByText('Vrijeme je isteklo, soba se zatvara…')).toBeTruthy()
  })

  it('traka napretka prati proteklo vrijeme', () => {
    const { container } = render(<RoomCountdown startsAt={START} endsAt={START + 60 * 60000} />)
    expect(container.querySelector('.countdown__fill').style.width).toBe('0%')

    act(() => {
      vi.advanceTimersByTime(30 * 60000)
    })

    expect(container.querySelector('.countdown__fill').style.width).toBe('50%')
  })

  it('traka ne ide preko 100 %', () => {
    const { container } = render(<RoomCountdown startsAt={START - 120 * 60000} endsAt={START - 60 * 60000} />)

    expect(container.querySelector('.countdown__fill').style.width).toBe('100%')
  })

  it('gasi odbrojavanje kad se makne sa zaslona', () => {
    const clearSpy = vi.spyOn(globalThis, 'clearInterval')
    const { unmount } = render(<RoomCountdown startsAt={START} endsAt={START + 60000} />)

    unmount()
    expect(clearSpy).toHaveBeenCalled()
  })
})
