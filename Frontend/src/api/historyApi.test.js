import { describe, expect, it } from 'vitest'
import { buildHistoryQuery } from './historyApi'

describe('buildHistoryQuery', () => {
  it('šalje samo popunjene filtre', () => {
    expect(buildHistoryQuery({ from: '', to: '', subjectId: '' })).toBe('page=0&size=10')
  })

  it('šalje datume, temu i stranicu', () => {
    expect(buildHistoryQuery({ from: '2026-12-01', to: '2026-12-31', subjectId: '6', page: 2 }))
      .toBe('from=2026-12-01&to=2026-12-31&subjectId=6&page=2&size=10')
  })
})
