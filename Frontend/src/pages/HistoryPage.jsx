import { useEffect, useState } from 'react'
import { useAuth } from '../context/authContext'
import { getRoomHistory } from '../api/historyApi'
import { fetchSubjects } from '../api/roomApi'
import HistoryFilters from '../components/history/HistoryFilters'
import RoomHistoryList from '../components/history/RoomHistoryList'
import Pagination from '../components/search/Pagination'
import '../components/history/History.css'

const EMPTY_FILTERS = { from: '', to: '', subjectId: '' }

// Povijest održanih soba (G3FR-376): sobe u kojima je korisnik sudjelovao, s filtrima i stranicama
function HistoryPage() {
  const { user } = useAuth()
  const [filters, setFilters] = useState(EMPTY_FILTERS)
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [error, setError] = useState(null)
  const [subjects, setSubjects] = useState([])

  useEffect(() => {
    let active = true
    fetchSubjects().then((list) => { if (active) setSubjects(list) })
    return () => { active = false }
  }, [])

  useEffect(() => {
    let active = true
    getRoomHistory(user.id, { ...filters, page })
      .then((result) => {
        if (!active) return
        setData(result)
        setError(null)
      })
      .catch((e) => { if (active) setError(e.message) })
    return () => { active = false }
  }, [user.id, filters, page])

  // Promjena filtra kreće od prve stranice
  function changeFilter(name, value) {
    setFilters((current) => ({ ...current, [name]: value }))
    setPage(0)
  }

  function resetFilters() {
    setFilters(EMPTY_FILTERS)
    setPage(0)
  }

  const rooms = data?.results ?? []

  return (
    <>
      <h1 className="page-title">Povijest soba</h1>

      <div className="card">
        <HistoryFilters filters={filters} subjects={subjects} onChange={changeFilter} onReset={resetFilters} />

        {error && <p className="server-error" role="alert">{error}</p>}
        {!error && data === null && <p>Učitavam…</p>}
        {!error && data !== null && rooms.length === 0 && (
          <p className="history-empty">Nema održanih soba za odabrane filtre.</p>
        )}

        {rooms.length > 0 && (
          <>
            <RoomHistoryList rooms={rooms} />
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </>
        )}
      </div>
    </>
  )
}

export default HistoryPage
