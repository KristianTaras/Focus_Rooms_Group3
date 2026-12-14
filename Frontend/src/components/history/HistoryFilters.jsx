// Filtri povijesti: datum od, datum do i tema
function HistoryFilters({ filters, subjects, onChange, onReset }) {
  function handleChange(event) {
    onChange(event.target.name, event.target.value)
  }

  const hasFilters = Object.values(filters).some((value) => value !== '')

  return (
    <div className="history-filters">
      <div className="form-field">
        <label htmlFor="history-from">Od</label>
        <input id="history-from" type="date" name="from" value={filters.from} max={filters.to || undefined}
          onChange={handleChange} />
      </div>
      <div className="form-field">
        <label htmlFor="history-to">Do</label>
        <input id="history-to" type="date" name="to" value={filters.to} min={filters.from || undefined}
          onChange={handleChange} />
      </div>
      <div className="form-field">
        <label htmlFor="history-subject">Tema</label>
        <select id="history-subject" name="subjectId" value={filters.subjectId} onChange={handleChange}>
          <option value="">Sve teme</option>
          {subjects.map((subject) => (
            <option key={subject.id} value={subject.id}>{subject.name}</option>
          ))}
        </select>
      </div>
      {hasFilters && (
        <button type="button" className="link-button history-filters__reset" onClick={onReset}>
          Očisti filtre
        </button>
      )}
    </div>
  )
}

export default HistoryFilters
