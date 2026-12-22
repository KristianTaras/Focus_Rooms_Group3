import { describe, expect, it } from 'vitest'
import { SUBJECTS, filterSubjects } from './subjectOptions'

describe('filterSubjects', () => {
  it('bez upita vraća sve predmete', () => {
    expect(filterSubjects(SUBJECTS, '')).toBe(SUBJECTS)
    expect(filterSubjects(SUBJECTS, '   ')).toBe(SUBJECTS)
  })

  it('ne gleda velika i mala slova', () => {
    expect(filterSubjects(SUBJECTS, 'BAZE').map((s) => s.name)).toEqual(['Baze podataka'])
  })

  it('pronalazi i dio naziva', () => {
    expect(filterSubjects(SUBJECTS, 'matematika')).toHaveLength(2)
  })

  it('zanemaruje kvačice u upitu i nazivu', () => {
    expect(filterSubjects(SUBJECTS, 'inzenjerstvo').map((s) => s.name)).toEqual(['Programsko inženjerstvo'])
    expect(filterSubjects([{ id: 99, name: 'Đakovo' }], 'dakovo')).toHaveLength(1)
  })

  it('vraća prazan popis kad nema pogotka', () => {
    expect(filterSubjects(SUBJECTS, 'kemija')).toEqual([])
  })
})
