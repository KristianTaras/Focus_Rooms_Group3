// Prethodna / sljedeća stranica; stranice se interno broje od 0, a korisniku prikazuju od 1
function Pagination({ page, totalPages, onPageChange }) {
  if (totalPages <= 1) return null

  return (
    <nav className="pagination" aria-label="Stranice rezultata">
      <button type="button" onClick={() => onPageChange(page - 1)} disabled={page === 0}>
        ← Prethodna
      </button>
      <span className="pagination__info">
        Stranica {page + 1} od {totalPages}
      </span>
      <button type="button" onClick={() => onPageChange(page + 1)} disabled={page >= totalPages - 1}>
        Sljedeća →
      </button>
    </nav>
  )
}

export default Pagination
