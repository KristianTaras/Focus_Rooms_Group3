import { STUDY_PROGRAMS, MIN_YEAR, MAX_YEAR } from '../../validation/profileValidation'
import { SUBJECTS } from '../profile/subjectOptions'

const YEARS = Array.from({ length: MAX_YEAR - MIN_YEAR + 1 }, (_, i) => MIN_YEAR + i)

// Polje za pretragu i filtri; samo prikazuje vrijednosti i javlja promjene
function UserSearchFilters({ filters, onChange, onReset }) {
  function handleChange(event) {
    onChange(event.target.name, event.target.value)
  }

  const hasFilters = Object.values(filters).some((value) => value !== '')

  return (
    <div className="search-filters">
      <input
        type="search"
        name="q"
        value={filters.q}
        onChange={handleChange}
        placeholder="Pretraži po imenu ili korisničkom imenu…"
        aria-label="Pretraga"
        className="search-filters__query"
      />

      <div className="search-filters__row">
        <select name="studyProgram" value={filters.studyProgram} onChange={handleChange} aria-label="Studij">
          <option value="">Svi studiji</option>
          {STUDY_PROGRAMS.map((program) => (
            <option key={program} value={program}>{program}</option>
          ))}
        </select>

        <select name="studyYear" value={filters.studyYear} onChange={handleChange} aria-label="Godina">
          <option value="">Sve godine</option>
          {YEARS.map((year) => (
            <option key={year} value={year}>{year}. godina</option>
          ))}
        </select>

        <select name="subjectId" value={filters.subjectId} onChange={handleChange} aria-label="Predmet">
          <option value="">Svi predmeti</option>
          {SUBJECTS.map((subject) => (
            <option key={subject.id} value={subject.id}>{subject.name}</option>
          ))}
        </select>

        {hasFilters && (
          <button type="button" className="link-button" onClick={onReset}>
            Očisti filtre
          </button>
        )}
      </div>
    </div>
  )
}

export default UserSearchFilters
