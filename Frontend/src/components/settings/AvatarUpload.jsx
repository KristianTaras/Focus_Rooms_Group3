import { useEffect, useState } from 'react'
import { deleteAvatar, getAvatarInfo, uploadAvatar } from '../../api/settingsApi'
import { validateAvatarFile } from '../../validation/avatarValidation'

// Odabir slike, pregled prije spremanja, spremanje i uklanjanje
function AvatarUpload({ userId, username }) {
  const [currentUrl, setCurrentUrl] = useState(null)
  const [file, setFile] = useState(null)
  const [previewUrl, setPreviewUrl] = useState(null)
  const [error, setError] = useState(null)
  const [notice, setNotice] = useState(null)
  const [busy, setBusy] = useState(false)

  useEffect(() => {
    let active = true
    getAvatarInfo(userId).then((url) => { if (active) setCurrentUrl(url) })
    return () => { active = false }
  }, [userId])

  // Oslobađa privremeni URL pregleda kad više nije potreban
  useEffect(() => () => { if (previewUrl) URL.revokeObjectURL(previewUrl) }, [previewUrl])

  function handleSelect(event) {
    const selected = event.target.files?.[0] ?? null
    setNotice(null)
    const message = validateAvatarFile(selected)
    setError(message)
    if (message) {
      setFile(null)
      setPreviewUrl(null)
      return
    }
    setFile(selected)
    setPreviewUrl(URL.createObjectURL(selected))
  }

  async function handleSave() {
    setBusy(true)
    setError(null)
    try {
      const saved = await uploadAvatar(userId, file)
      setCurrentUrl(saved.url)
      setFile(null)
      setPreviewUrl(null)
      setNotice('Slika spremljena')
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  async function handleRemove() {
    setBusy(true)
    setError(null)
    try {
      await deleteAvatar(userId)
      setCurrentUrl(null)
      setNotice('Slika uklonjena')
    } catch (e) {
      setError(e.message)
    } finally {
      setBusy(false)
    }
  }

  const shown = previewUrl ?? currentUrl

  return (
    <section className="settings-section">
      <h2>Profilna slika</h2>
      <div className="avatar-upload">
        <div className="avatar-upload__preview">
          {shown
            ? <img src={shown} alt={previewUrl ? 'Pregled nove slike' : 'Trenutna profilna slika'} />
            : <span aria-label="Nema slike">{username.slice(0, 2).toUpperCase()}</span>}
        </div>
        <div className="avatar-upload__actions">
          <label className="avatar-upload__pick">
            Odaberi sliku
            <input type="file" accept="image/png,image/jpeg,image/gif,image/webp"
              onChange={handleSelect} data-testid="avatar-input" />
          </label>
          <p className="settings-hint">PNG, JPG, GIF ili WEBP, najviše 8 MB</p>
          {file && <button type="button" onClick={handleSave} disabled={busy}>Spremi sliku</button>}
          {!file && currentUrl && (
            <button type="button" className="link-button" onClick={handleRemove} disabled={busy}>Ukloni sliku</button>
          )}
        </div>
      </div>
      {error && <p className="field-error" role="alert">{error}</p>}
      {notice && <p className="notice">{notice}</p>}
    </section>
  )
}

export default AvatarUpload
