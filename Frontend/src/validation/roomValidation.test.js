import { describe, expect, it } from 'vitest'
import { DURATION_OPTIONS, MAX_DURATION, MIN_DURATION, validateRoom } from './roomValidation'

const now = new Date('2026-05-10T10:00:00')
const valid = { date: '2026-05-10', time: '12:00', durationMinutes: 60 }

describe('DURATION_OPTIONS', () => {
  it('ide od 15 do 240 u koracima od 15', () => {
    expect(DURATION_OPTIONS[0]).toBe(MIN_DURATION)
    expect(DURATION_OPTIONS.at(-1)).toBe(MAX_DURATION)
    expect(DURATION_OPTIONS).toHaveLength(16)
  })
})

describe('validateRoom', () => {
  it('ispravan termin nema grešaka', () => {
    expect(validateRoom(valid, now)).toEqual({})
  })

  it('traži datum i vrijeme', () => {
    expect(validateRoom({ ...valid, date: '' }, now).date).toBe('Odaberi datum')
    expect(validateRoom({ ...valid, time: '' }, now).time).toBe('Odaberi vrijeme početka')
  })

  it('odbija termin u prošlosti', () => {
    expect(validateRoom({ ...valid, time: '09:00' }, now).time).toBe('Termin ne smije biti u prošlosti')
    expect(validateRoom({ ...valid, time: '10:00' }, now).time).toBe('Termin ne smije biti u prošlosti')
  })

  it('trajanje mora biti od 15 do 240 minuta', () => {
    const poruka = `Trajanje mora biti od ${MIN_DURATION} do ${MAX_DURATION} minuta`
    expect(validateRoom({ ...valid, durationMinutes: 10 }, now).durationMinutes).toBe(poruka)
    expect(validateRoom({ ...valid, durationMinutes: 300 }, now).durationMinutes).toBe(poruka)
    expect(validateRoom({ ...valid, durationMinutes: 'sat' }, now).durationMinutes).toBe(poruka)
  })

  it('trajanje mora biti višekratnik od 15 minuta', () => {
    expect(validateRoom({ ...valid, durationMinutes: 50 }, now).durationMinutes)
      .toBe('Trajanje mora biti višekratnik od 15 minuta')
  })

  it('bez zadanog vremena uspoređuje s trenutnim', () => {
    expect(validateRoom({ date: '2020-01-01', time: '10:00', durationMinutes: 60 }).time)
      .toBe('Termin ne smije biti u prošlosti')
  })
})
