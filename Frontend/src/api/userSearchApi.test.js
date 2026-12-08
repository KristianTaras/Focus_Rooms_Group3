import { describe, expect, it } from 'vitest'
import { buildSearchQuery } from './userSearchApi'

describe('buildSearchQuery', () => {
  it('šalje samo popunjene filtre', () => {
    expect(buildSearchQuery({ q: 'ana', studyProgram: '', studyYear: '', subjectId: '' }))
      .toBe('q=ana&page=0&size=10')
  })

  it('miče razmake s početka i kraja teksta', () => {
    expect(buildSearchQuery({ q: '  ana  ' })).toBe('q=ana&page=0&size=10')
  })

  it('preskače tekst koji je samo razmak', () => {
    expect(buildSearchQuery({ q: '   ', studyYear: '2' })).toBe('studyYear=2&page=0&size=10')
  })

  it('šalje sve filtre i stranicu', () => {
    const query = buildSearchQuery({
      q: 'ana', studyProgram: 'Programsko inženjerstvo', studyYear: '3', subjectId: '6', page: 2, size: 5,
    })
    const params = new URLSearchParams(query)

    expect(params.get('studyProgram')).toBe('Programsko inženjerstvo')
    expect(params.get('studyYear')).toBe('3')
    expect(params.get('subjectId')).toBe('6')
    expect(params.get('page')).toBe('2')
    expect(params.get('size')).toBe('5')
  })
})
