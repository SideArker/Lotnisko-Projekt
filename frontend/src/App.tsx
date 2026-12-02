import { useState } from 'react'
import { Link, Route, Routes } from 'react-router-dom'
import {
  INITIAL_FLIGHTS,
  INITIAL_GATES,
  INITIAL_LOUNGES,
  INITIAL_TICKETS,
} from './data/mock/mockPortalData'
import { OperationsPortal } from './features/operations/OperationsPortal'
import { PassengerPortal } from './features/passenger/PassengerPortal'
import { PublicBoardView } from './features/public/PublicBoardView'
import { Flight, Role, Ticket } from './types/portal'

export default function App() {
  const [role, setRole] = useState<Role>('passenger')
  const [flights, setFlights] = useState<Flight[]>(INITIAL_FLIGHTS)
  const [tickets, setTickets] = useState<Ticket[]>(INITIAL_TICKETS)
  const [gates] = useState(INITIAL_GATES)
  const [lounges] = useState(INITIAL_LOUNGES)

  const handleCheckIn = (ticketId: string) => {
    setTickets((prev) =>
      prev.map((t) => (t.id === ticketId ? { ...t, status: 'checked_in' } : t))
    )
  }

  const handleChangeFlightStatus = (
    flightId: string,
    status: Flight['status']
  ) => {
    setFlights((prev) =>
      prev.map((f) => (f.id === flightId ? { ...f, status } : f))
    )
  }

  const handleDeleteFlight = (flightId: string) => {
    setFlights((prev) => prev.filter((f) => f.id !== flightId))
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <div className="topbar__inner">
          <Link to="/" className="brand">
            KRK Portal
          </Link>

          <nav aria-label="Nawigacja główna" className="nav-links">
            <Link to="/">Tablica lotów</Link>
            <Link to="/app">Panel</Link>
            <Link to="/about">O projekcie</Link>
          </nav>

          <div className="role-switch">
            <label htmlFor="role-select">Rola: </label>
            <select
              id="role-select"
              value={role}
              onChange={(e) => setRole(e.target.value as Role)}
            >
              <option value="public">Publiczny</option>
              <option value="passenger">Pasażer</option>
              <option value="staff">Pracownik</option>
              <option value="admin">Administrator</option>
            </select>
          </div>
        </div>
      </header>

      <main className="main-content">
        <Routes>
          <Route path="/" element={<PublicBoardView flights={flights} />} />
          <Route
            path="/app"
            element={
              role === 'staff' || role === 'admin' ? (
                <OperationsPortal
                  role={role}
                  flights={flights}
                  gates={gates}
                  onChangeFlightStatus={handleChangeFlightStatus}
                  onDeleteFlight={handleDeleteFlight}
                />
              ) : (
                <PassengerPortal
                  tickets={tickets}
                  lounges={lounges}
                  onCheckIn={handleCheckIn}
                />
              )
            }
          />
          <Route
            path="/about"
            element={
              <section className="portal-container">
                <h2>O projekcie</h2>
                <p>Projekt Lotniska, łączący wykorzystanie bazy danych MariaDB, Reacta i Java.</p>
              </section>
            }
          />
        </Routes>
      </main>
    </div>
  )
}