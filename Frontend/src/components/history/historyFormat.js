const DAYS = ['ned', 'pon', 'uto', 'sri', 'čet', 'pet', 'sub']

function pad(number) {
  return String(number).padStart(2, '0')
}

// "pon, 01.12.2026. u 10:00" u lokalnom vremenu
export function formatRoomStart(isoTime) {
  const d = new Date(isoTime)
  return `${DAYS[d.getDay()]}, ${pad(d.getDate())}.${pad(d.getMonth() + 1)}.${d.getFullYear()}. u ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

// "10:05"
export function formatClock(isoTime) {
  const d = new Date(isoTime)
  return `${pad(d.getHours())}:${pad(d.getMinutes())}`
}
