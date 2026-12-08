import { useAuth } from '../context/authContext'
import { useUserSearch } from '../hooks/useUserSearch'
import UserSearchFilters from '../components/search/UserSearchFilters'
import UserSearchResults from '../components/search/UserSearchResults'
import Pagination from '../components/search/Pagination'
import '../components/search/UserSearch.css'

// Ekran pretrage korisnika (G3FR-365): polje, filtri, rezultati s gumbom "Dodaj" i stranice
function FindPeoplePage() {
  const { user } = useAuth()
  const search = useUserSearch(user.id)

  return (
    <>
      <h1 className="page-title">Pronađi ljude</h1>

      <div className="card">
        <UserSearchFilters
          filters={search.filters}
          onChange={search.changeFilter}
          onReset={search.resetFilters}
        />

        {search.error && <p className="server-error" role="alert">{search.error}</p>}

        {!search.error && search.loading && search.results.length === 0 && <p>Tražim…</p>}

        {!search.error && !search.loading && search.results.length === 0 && (
          <p className="search-empty">Nema korisnika koji odgovaraju pretrazi.</p>
        )}

        {search.results.length > 0 && (
          <>
            <p className="search-summary">Pronađeno: {search.totalResults}</p>
            <UserSearchResults results={search.results} currentUserId={user.id} />
            <Pagination page={search.page} totalPages={search.totalPages} onPageChange={search.setPage} />
          </>
        )}
      </div>
    </>
  )
}

export default FindPeoplePage
