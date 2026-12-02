import { LoungeInfo, Ticket } from '../../types/portal';

interface PassengerPortalProps {
  tickets: Ticket[];
  lounges: LoungeInfo[];
  onCheckIn: (ticketId: string) => void;
}

export function PassengerPortal({
  tickets,
  lounges,
  onCheckIn,
}: PassengerPortalProps) {
  return (
    <section className="portal-container">
      <h2>Panel pasażera — bilety i odprawa</h2>

      <div className="tickets-list">
        {tickets.map((ticket) => (
          <article key={ticket.id} className="ticket">
            <div className="ticket__main">
              <div className="ticket__meta">
                <span>Pasażer: {ticket.passengerName}</span>
                <span className="tabular">Odlot: {ticket.departureTime}</span>
              </div>
              <div className="ticket__route">{ticket.route}</div>
              <div className="ticket__flight tabular">Lot: {ticket.flightNumber}</div>
            </div>

            <div className="ticket__stub">
              <div className="tabular">Miejsce: {ticket.seat}</div>
              <div className="tabular">Bramka: {ticket.gate}</div>
              <div className="tabular">PNR: {ticket.pnr}</div>
              <div>
                Status:{' '}
                <strong>
                  {ticket.status === 'checked_in' ? 'Odprawiony' : 'Zarezerwowany'}
                </strong>
              </div>

              {ticket.status === 'booked' && (
                <button
                  type="button"
                  className="btn btn--primary"
                  onClick={() => onCheckIn(ticket.id)}
                >
                  Odpraw online
                </button>
              )}
            </div>
          </article>
        ))}
      </div>

      <div className="lounges-box">
        <h3>Saloniki VIP</h3>
        {lounges.map((lounge) => (
          <div key={lounge.id} className="lounge-row">
            <span>
              {lounge.name} ({lounge.terminal})
            </span>
            <span className="tabular">
              {lounge.guests} / {lounge.capacity} gości
            </span>
          </div>
        ))}
      </div>
    </section>
  );
}