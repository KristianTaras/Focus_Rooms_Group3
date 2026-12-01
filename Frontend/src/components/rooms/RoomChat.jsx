import { useEffect, useRef, useState } from 'react'
import './RoomChat.css'

const MAX_LENGTH = 1000

// Poruke s backenda prevedene na hrvatski
const CHAT_ERRORS = {
  'Message is empty': 'Poruka je prazna.',
  'Message is too long': `Poruka je preduga (najviše ${MAX_LENGTH} znakova).`,
  'You are not in this room': 'Nisi u ovoj sobi.',
  'Room is not active': 'Soba više nije aktivna.',
}

// 24-satno vrijeme, npr. "18:05"
function formatTime(ms) {
  return new Date(ms).toLocaleTimeString('hr-HR', { hour: '2-digit', minute: '2-digit' })
}

function RoomChat({ messages, currentUserId, onSend, error }) {
  const [text, setText] = useState('')
  const listRef = useRef(null)

  // Kad stigne nova poruka, pomakni se na dno
  useEffect(() => {
    const list = listRef.current
    if (list) {
      list.scrollTop = list.scrollHeight
    }
  }, [messages])

  function handleSubmit(event) {
    event.preventDefault()
    const content = text.trim()
    if (!content) {
      return
    }
    if (onSend(content)) {
      setText('')
    }
  }

  return (
    <section className="chat">
      <h2 className="chat__title">Chat</h2>

      <div className="chat__messages" ref={listRef}>
        {messages.length === 0 ? (
          <p className="chat__empty">Još nema poruka. Pozdravi ostale!</p>
        ) : (
          messages.map((message) => {
            const isMine = message.senderId === currentUserId

            return (
              <div key={message.id} className={`chat-message ${isMine ? 'chat-message--mine' : ''}`}>
                {!isMine && <span className="chat-message__author">{message.senderUsername}</span>}
                <p className="chat-message__text">{message.content}</p>
                <span className="chat-message__time">{formatTime(message.sentAt)}</span>
              </div>
            )
          })
        )}
      </div>

      {error && <p className="server-error">{CHAT_ERRORS[error] || error}</p>}

      <form className="chat__form" onSubmit={handleSubmit}>
        <input
          type="text"
          value={text}
          onChange={(event) => setText(event.target.value)}
          placeholder="Napiši poruku…"
          maxLength={MAX_LENGTH}
          aria-label="Poruka"
        />
        <button type="submit" disabled={!text.trim()}>
          Pošalji
        </button>
      </form>
    </section>
  )
}

export default RoomChat
