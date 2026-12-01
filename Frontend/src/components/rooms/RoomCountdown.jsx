import { useEffect, useState } from 'react'
import './RoomCountdown.css'

function pad(number) {
  return String(number).padStart(2, '0')
}

// 1500000 ms → "25:00", 3900000 ms → "1:05:00"
function formatRemaining(ms) {
  const totalSeconds = Math.max(0, Math.ceil(ms / 1000))
  const hours = Math.floor(totalSeconds / 3600)
  const minutes = Math.floor((totalSeconds % 3600) / 60)
  const seconds = totalSeconds % 60

  return hours > 0 ? `${hours}:${pad(minutes)}:${pad(seconds)}` : `${pad(minutes)}:${pad(seconds)}`
}

// Odbrojavanje do kraja sobe, osvježava se svake sekunde
function RoomCountdown({ startsAt, endsAt }) {
  const [now, setNow] = useState(() => Date.now())

  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000)
    return () => clearInterval(timer)
  }, [])

  const remaining = endsAt - now
  const elapsedShare = Math.min(1, Math.max(0, (now - startsAt) / (endsAt - startsAt)))

  return (
    <section className="countdown">
      <p className="countdown__label">Preostalo vrijeme</p>

      {remaining > 0 ? (
        <p className="countdown__time">{formatRemaining(remaining)}</p>
      ) : (
        <p className="countdown__done">Vrijeme je isteklo, soba se zatvara…</p>
      )}

      <div className="countdown__bar">
        <div className="countdown__fill" style={{ width: `${elapsedShare * 100}%` }} />
      </div>
    </section>
  )
}

export default RoomCountdown
