import { afterEach, describe, expect, it } from 'vitest'
import { cleanup, render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router-dom'
import RoomSummary from './RoomSummary'

afterEach(cleanup)

const timing = {
  startsAt: new Date('2026-05-10T12:00:00').getTime(),
  endsAt: new Date('2026-05-10T13:00:00').getTime(),
}

const attendees = [
  { userId: 7, username: 'ana_k' },
  { userId: 9, username: 'ivan_p' },
]

function renderSummary(props) {
  render(
    <MemoryRouter>
      <RoomSummary timing={timing} attendees={attendees} messageCount={12} currentUserId={7} {...props} />
    </MemoryRouter>,
  )
}

describe('RoomSummary', () => {
  it('prikazuje trajanje, broj poruka i ostale sudionike', () => {
    renderSummary()

    expect(screen.getByText('Soba je završila')).toBeTruthy()
    expect(screen.getByText('1 h')).toBeTruthy()
    expect(screen.getByText('12')).toBeTruthy()
    expect(screen.getByText('Učio/la si s: ivan_p')).toBeTruthy()
  })

  it('kad je korisnik bio sam javlja to', () => {
    renderSummary({ attendees: [{ userId: 7, username: 'ana_k' }] })

    expect(screen.getByText('Ovaj put si učio/la sam/a.')).toBeTruthy()
  })

  it('bez vremena ne prikazuje trajanje', () => {
    renderSummary({ timing: null })

    expect(screen.queryByText('Trajanje')).toBeNull()
  })

  it('prikazuje vrijeme završetka kad je poznato', () => {
    renderSummary({ closedAt: new Date('2026-05-10T13:05:00').getTime() })

    expect(screen.getByText('Završeno u')).toBeTruthy()
    expect(screen.getByText('13:05')).toBeTruthy()
  })

  it('bez vremena završetka ne prikazuje taj podatak', () => {
    renderSummary({ closedAt: null })

    expect(screen.queryByText('Završeno u')).toBeNull()
  })

  it('poveznicu na zapis nudi samo kad zna sobu', () => {
    renderSummary({ roomId: 11 })
    expect(screen.getByRole('link', { name: 'Pogledaj zapis' }).getAttribute('href')).toBe('/povijest/11')

    cleanup()
    renderSummary({ roomId: null })
    expect(screen.queryByRole('link', { name: 'Pogledaj zapis' })).toBeNull()
  })

  it('uvijek nudi povratak na početnu i novu sobu', () => {
    renderSummary()

    expect(screen.getByRole('link', { name: 'Natrag na početnu' }).getAttribute('href')).toBe('/')
    expect(screen.getByRole('link', { name: 'Zakaži novu sobu' }).getAttribute('href')).toBe('/sobe/nova')
  })
})
