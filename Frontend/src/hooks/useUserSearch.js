import { useEffect, useState } from 'react'
import { searchUsers } from '../api/userSearchApi'

export const EMPTY_FILTERS = { q: '', studyProgram: '', studyYear: '', subjectId: '' }
const PAGE_SIZE = 10
const DEBOUNCE_MS = 300

// Stanje pretrage: filtri, trenutna stranica i rezultati sa servera.
// Kad se promijeni filtar, kreće se ispočetka (stranica 0).
// Upit se šalje 300 ms nakon zadnjeg tipkanja, da ne ide zahtjev za svako slovo.
export function useUserSearch(userId) {
  const [filters, setFilters] = useState(EMPTY_FILTERS)
  const [page, setPage] = useState(0)
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState(null)

  useEffect(() => {
    let active = true
    const timer = setTimeout(() => {
      setLoading(true)
      searchUsers(userId, { ...filters, page, size: PAGE_SIZE })
        .then((result) => {
          if (!active) return
          setData(result)
          setError(null)
        })
        .catch((e) => {
          if (active) setError(e.message)
        })
        .finally(() => {
          if (active) setLoading(false)
        })
    }, DEBOUNCE_MS)

    return () => {
      active = false
      clearTimeout(timer)
    }
  }, [userId, filters, page])

  function changeFilter(name, value) {
    setFilters((current) => ({ ...current, [name]: value }))
    setPage(0)
  }

  function resetFilters() {
    setFilters(EMPTY_FILTERS)
    setPage(0)
  }

  return {
    filters,
    changeFilter,
    resetFilters,
    page,
    setPage,
    results: data?.results ?? [],
    totalResults: data?.totalResults ?? 0,
    totalPages: data?.totalPages ?? 0,
    loading,
    error,
  }
}
