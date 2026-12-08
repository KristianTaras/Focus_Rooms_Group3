import { afterEach, describe, expect, it } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import RoomBadges from './RoomBadges'

afterEach(cleanup)

describe('RoomBadges', () => {
  it('prikazuje temu sobe', () => {
    render(<RoomBadges subjectName="Matematika 1" isPrivate={false} />)

    expect(screen.getByText('Matematika 1')).toBeTruthy()
  })

  it('kad tema nije odabrana piše Bez teme', () => {
    render(<RoomBadges isPrivate={false} />)

    expect(screen.getByText('Bez teme')).toBeTruthy()
  })

  it('javna soba ima oznaku Javna', () => {
    render(<RoomBadges subjectName="Baze podataka" isPrivate={false} />)

    expect(screen.getByText('Javna')).toBeTruthy()
    expect(screen.queryByText('Privatna')).toBeNull()
  })

  it('privatna soba ima oznaku Privatna', () => {
    render(<RoomBadges subjectName="Baze podataka" isPrivate />)

    expect(screen.getByText('Privatna')).toBeTruthy()
    expect(screen.queryByText('Javna')).toBeNull()
  })
})
