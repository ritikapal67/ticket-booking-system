import { useEffect, useState } from 'react'
import './App.css'

const API = 'http://localhost:8080/api'

function App() {
  const [events, setEvents] = useState([])
  const [selectedEvent, setSelectedEvent] = useState(null)
  const [seats, setSeats] = useState([])
  const [selectedSeat, setSelectedSeat] = useState(null)
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [message, setMessage] = useState(null)
  const [loading, setLoading] = useState(false)

  const loadSeats = (eventId) => {
    fetch(`${API}/events/${eventId}/seats`)
      .then((res) => res.json())
      .then((data) => setSeats(data.sort((a, b) => a.id - b.id)))
      .catch(() => setMessage({ type: 'error', text: 'Could not load seats.' }))
  }

  useEffect(() => {
    fetch(`${API}/events`)
      .then((res) => res.json())
      .then((data) => {
        setEvents(data)
        if (data.length > 0) setSelectedEvent(data[0])
      })
      .catch(() =>
        setMessage({ type: 'error', text: 'Cannot reach the server. Is the Spring Boot app running?' })
      )
  }, [])

  useEffect(() => {
    if (selectedEvent) loadSeats(selectedEvent.id)
  }, [selectedEvent])

  const chooseSeat = (seat) => {
    if (seat.status === 'BOOKED') return
    setMessage(null)
    setSelectedSeat(seat)
  }

  const bookSeat = async (e) => {
    e.preventDefault()
    setLoading(true)
    setMessage(null)
    try {
      const userRes = await fetch(`${API}/users`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ name, email }),
      })
      if (!userRes.ok) throw new Error('user')
      const user = await userRes.json()

      const bookRes = await fetch(`${API}/bookings`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ userId: user.id, seatId: selectedSeat.id }),
      })

      if (bookRes.status === 409) {
        setMessage({
          type: 'error',
          text: `Sorry, seat ${selectedSeat.seatNumber} was just booked by someone else. Please choose another seat.`,
        })
      } else if (!bookRes.ok) {
        throw new Error('booking')
      } else {
        setMessage({ type: 'success', text: `🎉 Seat ${selectedSeat.seatNumber} booked for ${name}!` })
      }
      setSelectedSeat(null)
      loadSeats(selectedEvent.id)
    } catch {
      setMessage({ type: 'error', text: 'Something went wrong. Please try again.' })
    } finally {
      setLoading(false)
    }
  }

  return (
    <div className="app">
      <header className="header">
        <h1>🎟️ Ticket Booking</h1>
        <p>Pick a seat. Two people can never book the same one.</p>
      </header>

      {message && <p className={message.type === 'error' ? 'error' : 'success'}>{message.text}</p>}

      <div className="events">
        {events.map((event) => (
          <button
            key={event.id}
            className={selectedEvent?.id === event.id ? 'event-btn active' : 'event-btn'}
            onClick={() => {
              setSelectedEvent(event)
              setSelectedSeat(null)
            }}
          >
            {event.name}
          </button>
        ))}
      </div>

      {selectedEvent && (
        <section className="card">
          <h2>{selectedEvent.name}</h2>
          <p className="muted">
            📍 {selectedEvent.venue} · 🗓️ {new Date(selectedEvent.eventDate).toLocaleString()}
          </p>

          <div className="legend">
            <span><i className="dot available"></i> Available</span>
            <span><i className="dot booked"></i> Booked</span>
            <span><i className="dot selected"></i> Selected</span>
          </div>

          <div className="seat-grid">
            {seats.map((seat) => {
              const booked = seat.status === 'BOOKED'
              const isSelected = selectedSeat?.id === seat.id
              const cls = booked ? 'seat booked' : isSelected ? 'seat available selected' : 'seat available'
              return (
                <button key={seat.id} className={cls} disabled={booked} onClick={() => chooseSeat(seat)}>
                  <strong>{seat.seatNumber}</strong>
                  <small>₹{seat.price}</small>
                </button>
              )
            })}
          </div>

          {selectedSeat && (
            <form className="booking-form" onSubmit={bookSeat}>
              <h3>Book seat {selectedSeat.seatNumber} · ₹{selectedSeat.price}</h3>
              <input
                type="text"
                placeholder="Your name"
                value={name}
                onChange={(e) => setName(e.target.value)}
                required
              />
              <input
                type="email"
                placeholder="Your email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
              <button type="submit" className="book-btn" disabled={loading}>
                {loading ? 'Booking...' : 'Confirm booking'}
              </button>
            </form>
          )}
        </section>
      )}
    </div>
  )
}

export default App