import { describe, expect, it } from 'vitest'
import { MAX_YEAR, MIN_YEAR, STUDY_PROGRAMS, validateProfile } from './profileValidation'

const valid = {
  firstName: 'Ana',
  lastName: 'Kovač',
  studyProgram: STUDY_PROGRAMS[0],
  studyYear: 3,
  subjectIds: [1, 2],
}

describe('validateProfile', () => {
  it('ispravan unos nema grešaka', () => {
    expect(validateProfile(valid)).toEqual({})
  })

  it('ime i prezime moraju imati barem 2 znaka', () => {
    expect(validateProfile({ ...valid, firstName: ' A ' }).firstName).toBe('Ime je obavezno (najmanje 2 znaka)')
    expect(validateProfile({ ...valid, lastName: '' }).lastName).toBe('Prezime je obavezno (najmanje 2 znaka)')
  })

  it('studij mora biti s popisa', () => {
    expect(validateProfile({ ...valid, studyProgram: 'Nepostojeći studij' }).studyProgram).toBe('Odaberi studij')
  })

  it('godina studija mora biti cijeli broj od 1 do 5', () => {
    const poruka = `Godina studija mora biti od ${MIN_YEAR} do ${MAX_YEAR}`
    expect(validateProfile({ ...valid, studyYear: 0 }).studyYear).toBe(poruka)
    expect(validateProfile({ ...valid, studyYear: 6 }).studyYear).toBe(poruka)
    expect(validateProfile({ ...valid, studyYear: 'druga' }).studyYear).toBe(poruka)
    expect(validateProfile({ ...valid, studyYear: 2.5 }).studyYear).toBe(poruka)
    expect(validateProfile({ ...valid, studyYear: '4' }).studyYear).toBeUndefined()
  })

  it('traži barem jedan predmet', () => {
    expect(validateProfile({ ...valid, subjectIds: [] }).subjectIds).toBe('Odaberi barem jedan predmet')
    expect(validateProfile({ ...valid, subjectIds: undefined }).subjectIds).toBe('Odaberi barem jedan predmet')
  })
})
