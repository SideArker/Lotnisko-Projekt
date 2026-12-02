import { StatusBadge } from '../../components/StatusBadge';
import { Flight, GateInfo, Role } from '../../types/portal';

interface OperationsPortalProps {
  role: Role;
  flights: Flight[];
  gates: GateInfo[];
  onChangeFlightStatus: (flightId: string, status: Flight['status']) => void;
  onDeleteFlight: (flightId: string) => void;
}

export function OperationsPortal({
  role,
  flights,
  gates,
  onChangeFlightStatus,
  onDeleteFlight,
}: OperationsPortalProps) {
  const isAdmin = role === 'admin';

  return (
    <section className="portal-container">
      <h2>Panel operacyjny ({role})</h2>

      <div className="kpi-grid">
        <div className="kpi-card">
          <span>Aktywne loty</span>
          <strong className="tabular">{flights.length}</strong>
        </div>
        <div className="kpi-card">
          <span>Bramki w systemie</span>
          <strong className="tabular">{gates.length}</strong>
        </div>
      </div>

      <div className="table-wrap">
        <table className="flights-table">
          <thead>
            <tr>
              <th>Lot</th>
              <th>Trasa</th>
              <th>Bramka</th>
              <th>Status</th>
              <th>Zmiana statusu</th>
              {isAdmin && <th>Akcje</th>}
            </tr>
          </thead>
          <tbody>
            {flights.map((flight) => (
              <tr key={flight.id}>
                <td className="tabular">{flight.flightNumber}</td>
                <td>
                  {flight.origin} → {flight.destination}
                </td>
                <td className="tabular">{flight.gate}</td>
                <td>
                  <StatusBadge status={flight.status} />
                </td>
                <td>
                  <select
                    aria-label={`Status lotu ${flight.flightNumber}`}
                    value={flight.status}
                    onChange={(e) =>
                      onChangeFlightStatus(
                        flight.id,
                        e.target.value as Flight['status']
                      )
                    }
                  >
                    <option value="scheduled">Planowy</option>
                    <option value="boarding">Boarding</option>
                    <option value="departed">Wystartował</option>
                    <option value="delayed">Opóźniony</option>
                    <option value="cancelled">Odwołany</option>
                  </select>
                </td>
                {isAdmin && (
                  <td>
                    <button
                      type="button"
                      className="btn btn--danger"
                      onClick={() => onDeleteFlight(flight.id)}
                    >
                      Usuń
                    </button>
                  </td>
                )}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}