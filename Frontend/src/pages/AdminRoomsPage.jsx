import { useCallback, useEffect, useState } from 'react'
import { useAuth } from '../context/authContext'
import { getAdminRooms } from '../api/adminApi'
import { formatRoomStart } from '../components/history/historyFormat'
import { formatDuration } from '../components/rooms/roomTime'
import '../components/history/History.css'

const STATUS_LABELS = {
  SCHEDULED: 'Zakazana',
  ACTIVE: 'Aktivna',
  CLOSED: 'Završena',
}

function AdminRoomsPage() {
  const { user } = useAuth()
  const [status, setStatus] = useState('')
  const [rooms, setRooms] = useState([])
  const [error, setError] = useState(null)
  const [loaded, setLoaded] = useState(false)
  const [busy, setBusy] = useState(false)

  const fetchRooms = useCallback(() => (
    getAdminRooms(user.id, status)
      .then((result) => {
        setRooms(result)
        setError(null)
      })
      .catch((e) => setError(e.message))
      .finally(() => setLoaded(true))
  ), [user.id, status])

  useEffect(() => {
    fetchRooms()
    const timer = setInterval(fetchRooms, 15000)
    return () => clearInterval(timer)
  }, [fetchRooms])

  function refresh() {
    setBusy(true)
    fetchRooms().finally(() => setBusy(false))
  }

  return (
    <>
      <h1 className="page-title">Sve sobe</h1>

      <div className="card">
        <div className="admin-toolbar">
          <select value={status} onChange={(event) => setStatus(event.target.value)} aria-label="Status">
            <option value="">Sve sobe</option>
            <option value="ACTIVE">Aktivne</option>
            <option value="CLOSED">Završene</option>
            <option value="SCHEDULED">Zakazane</option>
          </select>
          <button type="button" onClick={refresh} disabled={busy}>Osvježi</button>
        </div>

        {error && <p className="server-error" role="alert">{error}</p>}
        {!error && loaded && rooms.length === 0 && <p className="history-empty">Nema soba za prikaz.</p>}

        {!error && rooms.length > 0 && (
          <table className="admin-table">
            <thead>
              <tr>
                <th>Soba</th>
                <th>Početak</th>
                <th>Trajanje</th>
                <th>Tema</th>
                <th>Domaćin</th>
                <th>Sudionici</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {rooms.map((room) => (
                <tr key={room.roomId}>
                  <td>#{room.roomId}</td>
                  <td>{formatRoomStart(room.startTime)}</td>
                  <td>{formatDuration(room.durationMinutes)}</td>
                  <td>{room.subjectName || 'bez teme'}</td>
                  <td>{room.hostUsername}</td>
                  <td>{room.participantCount}</td>
                  <td>{STATUS_LABELS[room.status] || room.status}</td>
                </tr>
              ))}
            </tbody>
          </table>
        )}
      </div>
    </>
  )
}

export default AdminRoomsPage
