import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { StatusBadge } from '../../components/StatusBadge';
import { Flight } from '../../types/portal';

interface PublicBoardViewProps {
  flights: Flight[];
}

export function PublicBoardView({ flights }: PublicBoardViewProps) {
  const [query, setQuery] = useState('');

  const filteredFlights = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return flights;
    return flights.filter(
      (f) =>
        f.flightNumber.toLowerCase().includes(q) ||
        f.destination.toLowerCase().includes(q) ||
        f.airline.toLowerCase().includes(q)
    );
  }, [flights, query]);

  return (
    <section className="portal-container">
      <div className="hero">
        <h1>Tablica odlotów — Kraków Airport (T1)</h1>
        <p>Sprawdź aktualny status rejsu, bramkę oraz przejdź do panelu podróży.</p>
        <div className="hero__actions">
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Szukaj po numerze lotu, kierunku (np. WAW) lub linii..."
            aria-label="Wyszukaj lot"
            className="search-input"
          />
          <Link to="/app" className="btn btn--primary">
            Otwórz panel
          </Link>
        </div>
      </div>

      <div className="table-wrap">
        <table className="flights-table">
          <thead>
            <tr>
              <th>Lot</th>
              <th>Kierunek</th>
              <th>Linia</th>
              <th>Odlot</th>
              <th>Bramka</th>
              <th>Status</th>
            </tr>
          </thead>
          <tbody>
            {filteredFlights.map((flight) => (
              <tr key={flight.id}>
                <td className="tabular">{flight.flightNumber}</td>
                <td>
                  {flight.origin} → {flight.destination}
                </td>
                <td>{flight.airline}</td>
                <td className="tabular">{flight.departureTime}</td>
                <td className="tabular">{flight.gate}</td>
                <td>
                  <StatusBadge status={flight.status} />
                </td>
              </tr>
            ))}
            {filteredFlights.length === 0 && (
              <tr>
                <td colSpan={6}>Brak lotów pasujących do wyszukiwania.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}