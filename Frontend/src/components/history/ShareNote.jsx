import { useState } from 'react'
import { shareNote } from '../../api/noteApi'

function ShareNote({ userId, roomId, participants }) {
  const [selected, setSelected] = useState([])
  const [format, setFormat] = useState('txt')
  const [notice, setNotice] = useState(null)
  const [error, setError] = useState(null)
  const [busy, setBusy] = useState(false)

  function toggle(id) {
    setNotice(null)
    setSelected((current) =>
      current.includes(id) ? current.filter((value) => value !== id) : [...current, id])
  }

  async function handleShare() {
    setBusy(true)
    setError(null)
    setNotice(null)
    try {
      const result = await shareNote(userId, roomId, selected, format)
      setNotice(`Podijeljeno (${result.shared})`)
      setSelected([])
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  if (participants.length === 0) {
    return <p className="history-empty">U sobi nema drugih sudionika s kojima bi podijelio bilješke.</p>
  }

  return (
    <div className="share-note">
      <ul className="share-note__list">
        {participants.map((person) => (
          <li key={person.userId}>
            <label className="share-note__option">
              <input
                type="checkbox"
                checked={selected.includes(person.userId)}
                onChange={() => toggle(person.userId)}
              />
              {person.username}
            </label>
          </li>
        ))}
      </ul>

      <div className="share-note__actions">
        <select value={format} onChange={(event) => setFormat(event.target.value)} aria-label="Format">
          <option value="txt">.txt</option>
          <option value="pdf">.pdf</option>
        </select>
        <button type="button" onClick={handleShare} disabled={busy || selected.length === 0}>
          Podijeli
        </button>
      </div>

      {notice && <p className="notice">{notice}</p>}
      {error && <p className="server-error" role="alert">{error}</p>}
    </div>
  )
}

export default ShareNote
