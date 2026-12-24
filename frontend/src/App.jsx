import { useCallback, useEffect, useState } from 'react'
import './App.css'

// Where the backend is. Set VITE_API_URL when building for Docker or hosting.
const API = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'
const AUTH_KEY = 'ticket-booking-auth'

const loadAuth = () => {
  try {
    return JSON.parse(localStorage.getItem(AUTH_KEY))
  } catch {
    return null
  }
}

// Reads the {"error": "..."} body the backend sends, if there is one.
const errorText = async (res, fallback) => {
  try {
    const body = await res.json()
    return body.error || fallback
  } catch {
    return fallback
  }
}

function AuthForm({ onLoggedIn }) {
  const [mode, setMode] = useState('login')
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [loading, setLoading] = useState(false)

  const submit = async (e) => {
    e.preventDefault()
    setLoading(true)
    setError(null)
    try {
      const body = mode === 'register' ? { name, email, password } : { email, password }
      const res = await fetch(`${API}/auth/${mode}`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      if (!res.ok) {
        setError(await errorText(res, 'Something went wrong. Please try again.'))
        return
      }
      onLoggedIn(await res.json())
    } catch {
      setError('Cannot reach the server. Is the Spring Boot app running?')
    } finally {
      setLoading(false)
    }
  }

  const switchMode = (next) => {
    setMode(next)
    setError(null)
  }

  return (
    <section className="card auth-card">
      <div className="auth-tabs">
        <button
          type="button"
          className={mode === 'login' ? 'auth-tab active' : 'auth-tab'}
          onClick={() => switchMode('login')}
        >
          Log in
        </button>
        <button
          type="button"
          className={mode === 'register' ? 'auth-tab active' : 'auth-tab'}
          onClick={() => switchMode('register')}
        >
          Create account
        </button>
      </div>

      <form className="booking-form auth-form" onSubmit={submit}>
        {error && <p className="error">{error}</p>}
        {mode === 'register' && (
          <input
            type="text"
            placeholder="Your name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            autoComplete="name"
            required
          />
        )}
        <input
          type="email"
          placeholder="Email"
          value={email}
          onChange={(e) => setEmail(e.target.value)}
          autoComplete="email"
          required
        />
        <input
          type="password"
          placeholder={mode === 'register' ? 'Password (at least 6 characters)' : 'Password'}
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          autoComplete={mode === 'register' ? 'new-password' : 'current-password'}
          minLength={mode === 'register' ? 6 : undefined}
          required
        />
        <button type="submit" className="book-btn" disabled={loading}>
          {loading ? 'Please wait...' : mode === 'register' ? 'Create account' : 'Log in'}
        </button>
      </form>
    </section>
  )
}

// Only shown to admins. The backend checks the role too, so hiding it is not the protection.
function AdminPanel({ authFetch, selectedEvent, onEventCreated, onSeatsAdded }) {
  const [name, setName] = useState('')
  const [venue, setVenue] = useState('')
  const [eventDate, setEventDate] = useState('')
  const [seatNumbers, setSeatNumbers] = useState('')
  const [price, setPrice] = useState('')
  const [notice, setNotice] = useState(null)
  const [busy, setBusy] = useState(false)

  const send = async (url, body, fallback) => {
    setBusy(true)
    setNotice(null)
    try {
      const res = await authFetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body),
      })
      if (res.status === 401) return null
      if (!res.ok) {
        setNotice({ type: 'error', text: await errorText(res, fallback) })
        return null
      }
      return await res.json()
    } catch {
      setNotice({ type: 'error', text: fallback })
      return null
    } finally {
      setBusy(false)
    }
  }

  const createEvent = async (e) => {
    e.preventDefault()
    const event = await send(`${API}/events`, { name, venue, eventDate }, 'Could not create the event.')
    if (!event) return
    setName('')
    setVenue('')
    setEventDate('')
    setNotice({ type: 'success', text: `Event "${event.name}" created. Now add seats to it below.` })
    onEventCreated(event)
  }

  const addSeats = async (e) => {
    e.preventDefault()
    const numbers = seatNumbers.split(/[\s,]+/).filter(Boolean)
    if (numbers.length === 0) {
      setNotice({ type: 'error', text: 'Enter at least one seat number, for example A1, A2, A3.' })
      return
    }
    const body = numbers.map((seatNumber) => ({ seatNumber, price: Number(price) }))
    const added = await send(`${API}/events/${selectedEvent.id}/seats`, body, 'Could not add the seats.')
    if (!added) return
    setSeatNumbers('')
    setNotice({ type: 'success', text: `Added ${added.length} seat(s) to ${selectedEvent.name}.` })
    onSeatsAdded()
  }

  return (
    <section className="card admin-panel">
      <h2>Admin</h2>
      {notice && <p className={notice.type === 'error' ? 'error' : 'success'}>{notice.text}</p>}

      <form className="booking-form admin-form" onSubmit={createEvent}>
        <h3>Create an event</h3>
        <input type="text" placeholder="Event name" value={name} onChange={(e) => setName(e.target.value)} required />
        <input type="text" placeholder="Venue" value={venue} onChange={(e) => setVenue(e.target.value)} required />
        <input
          type="datetime-local"
          aria-label="Event date and time"
          value={eventDate}
          onChange={(e) => setEventDate(e.target.value)}
          required
        />
        <button type="submit" className="book-btn" disabled={busy}>
          Create event
        </button>
      </form>

      {selectedEvent && (
        <form className="booking-form admin-form" onSubmit={addSeats}>
          <h3>Add seats to {selectedEvent.name}</h3>
          <input
            type="text"
            placeholder="Seat numbers, e.g. A1, A2, A3"
            value={seatNumbers}
            onChange={(e) => setSeatNumbers(e.target.value)}
            required
          />
          <input
            type="number"
            placeholder="Price per seat (₹)"
            min="0"
            step="any"
            value={price}
            onChange={(e) => setPrice(e.target.value)}
            required
          />
          <button type="submit" className="book-btn" disabled={busy}>
            Add seats
          </button>
        </form>
      )}
    </section>
  )
}

function App() {
  const [auth, setAuth] = useState(loadAuth)
  const [events, setEvents] = useState([])
  const [selectedEvent, setSelectedEvent] = useState(null)
  const [seats, setSeats] = useState([])
  const [selectedSeat, setSelectedSeat] = useState(null)
  const [myBookings, setMyBookings] = useState([])
  const [message, setMessage] = useState(null)
  const [loading, setLoading] = useState(false)
  // Booking waiting for "Yes, cancel", and the one being cancelled right now.
  const [confirmCancelId, setConfirmCancelId] = useState(null)
  const [cancellingId, setCancellingId] = useState(null)

  const isAdmin = auth?.user?.role === 'ADMIN'

  const saveAuth = (data) => {
    localStorage.setItem(AUTH_KEY, JSON.stringify(data))
    setAuth(data)
    setMessage({ type: 'success', text: `Welcome, ${data.user.name}!` })
  }

  const logout = useCallback((text) => {
    localStorage.removeItem(AUTH_KEY)
    setAuth(null)
    setMyBookings([])
    setMessage(text ? { type: 'error', text } : null)
  }, [])

  // fetch() that sends the JWT. An expired or invalid token logs the user out.
  const authFetch = useCallback(
    (url, options = {}) =>
      fetch(url, {
        ...options,
        headers: { ...options.headers, Authorization: `Bearer ${auth?.token}` },
      }).then((res) => {
        if (res.status === 401) logout('Your session has expired. Please log in again.')
        return res
      }),
    [auth, logout]
  )

  const loadSeats = (eventId) => {
    fetch(`${API}/events/${eventId}/seats`)
      .then((res) => res.json())
      .then((data) => setSeats(data.sort((a, b) => a.id - b.id)))
      .catch(() => setMessage({ type: 'error', text: 'Could not load seats.' }))
  }

  const loadMyBookings = useCallback(
    () =>
      authFetch(`${API}/bookings`)
        .then((res) => (res.ok ? res.json() : []))
        .then(setMyBookings)
        .catch(() => {}),
    [authFetch]
  )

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

  useEffect(() => {
    if (auth) loadMyBookings()
  }, [auth, loadMyBookings])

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
      const res = await authFetch(`${API}/bookings`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ seatId: selectedSeat.id }),
      })

      if (res.status === 401) return
      if (res.status === 409) {
        setMessage({
          type: 'error',
          text: `Sorry, seat ${selectedSeat.seatNumber} was just booked by someone else. Please choose another seat.`,
        })
      } else if (!res.ok) {
        setMessage({ type: 'error', text: await errorText(res, 'Something went wrong. Please try again.') })
      } else {
        setMessage({ type: 'success', text: `🎉 Seat ${selectedSeat.seatNumber} booked for ${auth.user.name}!` })
        loadMyBookings()
      }
      setSelectedSeat(null)
      loadSeats(selectedEvent.id)
    } catch {
      setMessage({ type: 'error', text: 'Something went wrong. Please try again.' })
    } finally {
      setLoading(false)
    }
  }

  const cancelBooking = async (booking) => {
    setCancellingId(booking.id)
    setMessage(null)
    try {
      const res = await authFetch(`${API}/bookings/${booking.id}`, { method: 'DELETE' })
      if (res.status === 401) return
      if (!res.ok) {
        setMessage({ type: 'error', text: await errorText(res, 'Could not cancel the booking. Please try again.') })
      } else {
        setMessage({
          type: 'success',
          text: `Booking for seat ${booking.seat.seatNumber} (${booking.seat.event.name}) cancelled. The seat is free again.`,
        })
      }
      loadMyBookings()
      if (selectedEvent) loadSeats(selectedEvent.id)
    } catch {
      setMessage({ type: 'error', text: 'Could not cancel the booking. Please try again.' })
    } finally {
      setCancellingId(null)
      setConfirmCancelId(null)
    }
  }

  return (
    <div className="app">
      <header className="header">
        <h1>🎟️ Ticket Booking</h1>
        <p>Pick a seat. Two people can never book the same one.</p>
        {auth && (
          <div className="user-bar">
            <span>
              Logged in as <strong>{auth.user.name}</strong> ({auth.user.email})
              {isAdmin && <span className="admin-badge">Admin</span>}
            </span>
            <button type="button" className="link-btn" onClick={() => logout()}>
              Log out
            </button>
          </div>
        )}
      </header>

      {message && <p className={message.type === 'error' ? 'error' : 'success'}>{message.text}</p>}

      {!auth && <AuthForm onLoggedIn={saveAuth} />}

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
              {auth ? (
                <button type="submit" className="book-btn" disabled={loading}>
                  {loading ? 'Booking...' : `Confirm booking as ${auth.user.name}`}
                </button>
              ) : (
                <p className="muted">Log in or create an account above to book this seat.</p>
              )}
            </form>
          )}
        </section>
      )}

      {isAdmin && (
        <AdminPanel
          authFetch={authFetch}
          selectedEvent={selectedEvent}
          onEventCreated={(event) => {
            setEvents((prev) => [...prev, event])
            setSelectedEvent(event)
            setSelectedSeat(null)
          }}
          onSeatsAdded={() => loadSeats(selectedEvent.id)}
        />
      )}

      {auth && myBookings.length > 0 && (
        <section className="card my-bookings">
          <h2>My bookings</h2>
          <ul>
            {myBookings.map((b) => (
              <li key={b.id}>
                <div className="booking-info">
                  <span>
                    <strong>{b.seat.event.name}</strong> · seat {b.seat.seatNumber} · ₹{b.seat.price}
                  </span>
                  <span className="muted">Booked {new Date(b.bookedAt).toLocaleString()}</span>
                </div>
                <div className="booking-actions">
                  {confirmCancelId === b.id ? (
                    <>
                      <span className="muted">Cancel this booking?</span>
                      <button
                        type="button"
                        className="cancel-btn danger"
                        disabled={cancellingId === b.id}
                        onClick={() => cancelBooking(b)}
                      >
                        {cancellingId === b.id ? 'Cancelling...' : 'Yes, cancel'}
                      </button>
                      <button
                        type="button"
                        className="cancel-btn"
                        disabled={cancellingId === b.id}
                        onClick={() => setConfirmCancelId(null)}
                      >
                        Keep
                      </button>
                    </>
                  ) : (
                    <button type="button" className="cancel-btn" onClick={() => setConfirmCancelId(b.id)}>
                      Cancel
                    </button>
                  )}
                </div>
              </li>
            ))}
          </ul>
        </section>
      )}
    </div>
  )
}

export default App
