package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Passenger;
import pl.lotnisko.backend.model.Ticket;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class TicketRepository {

    private final JdbcTemplate jdbcTemplate;

    public TicketRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT =
            "SELECT " + FlightRepository.COLUMNS + """
            , tk.ticket_id, tk.seat_number, tk.travel_class, tk.price,
              tk.purchase_date, tk.status AS ticket_status,
              p.passenger_id, p.first_name, p.last_name,
              p.phone_number, p.email,
              pc.country_code AS passenger_country_code,
              pc.name AS passenger_country_name,
              pc.phone_prefix AS passenger_country_phone
            """ + FlightRepository.FROM_CLAUSE + """
             JOIN tickets tk ON tk.flight_id = f.flight_id
             JOIN passengers p ON p.passenger_id = tk.passenger_id
             JOIN countries pc ON pc.country_code = p.citizenship_country_code
            """;

    public List<Ticket> findAll() {
        return jdbcTemplate.query(
                SELECT,
                (resultSet, rowNumber) -> mapTicket(resultSet)
        );
    }

    public Optional<Ticket> findById(UUID id) {
        return jdbcTemplate.query(
                SELECT + " WHERE tk.ticket_id = ?",
                (resultSet, rowNumber) -> mapTicket(resultSet),
                id.toString()
        ).stream().findFirst();
    }

    /** Locks the ticket row; returns false when the ticket does not exist. */
    public boolean lockById(UUID id) {
        return !jdbcTemplate.query(
                "SELECT ticket_id FROM tickets WHERE ticket_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getString("ticket_id"),
                id.toString()
        ).isEmpty();
    }

    public void updateStatus(UUID id, String status) {
        jdbcTemplate.update("UPDATE tickets SET status = ? WHERE ticket_id = ?", status, id.toString());
    }

    public boolean existsByFlightIdAndSeatNumber(
            Integer flightId, String seatNumber
    ) {
        return exists(
                """
                SELECT COUNT(*) FROM tickets
                WHERE flight_id = ? AND seat_number = ?
                  AND (status IS NULL OR status <> 'cancelled')
                """,
                flightId,
                seatNumber
        );
    }

    public boolean existsByFlightAndPassenger(
            Integer flightId, Integer passengerId
    ) {
        return exists(
                """
                SELECT COUNT(*) FROM tickets
                WHERE flight_id = ? AND passenger_id = ?
                  AND (status IS NULL OR status <> 'cancelled')
                """,
                flightId,
                passengerId
        );
    }

    public long countActiveByFlight(Integer flightId) {
        Long count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM tickets
                WHERE flight_id = ?
                  AND (status IS NULL OR status <> 'cancelled')
                """,
                Long.class,
                flightId
        );

        return count == null ? 0 : count;
    }

    public Ticket save(Ticket ticket) {
        UUID id = UUID.randomUUID();

        String sql = """
                INSERT INTO tickets (
                    ticket_id, passenger_id, flight_id, seat_number,
                    travel_class, price, purchase_date, status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(sql);

            statement.setString(1, id.toString());
            statement.setInt(
                    2, ticket.getPassenger().getPassengerId()
            );
            statement.setInt(
                    3, ticket.getFlight().getFlightId()
            );
            statement.setString(4, ticket.getSeatNumber());
            statement.setString(5, ticket.getTravelClass());
            statement.setBigDecimal(6, ticket.getPrice());

            FlightRepository.setInstant(
                    statement, 7, ticket.getPurchaseDate()
            );

            statement.setString(8, ticket.getStatus());
            return statement;
        });


        ticket.setTicketId(id);
        return ticket;
    }

    private boolean exists(String sql, Object... parameters) {
        Integer count = jdbcTemplate.queryForObject(
                sql, Integer.class, parameters
        );

        return count != null && count > 0;
    }

    private static Ticket mapTicket(
            ResultSet resultSet
    ) throws SQLException {
        Passenger passenger = new Passenger();
        passenger.setPassengerId(resultSet.getInt("passenger_id"));
        passenger.setFirstName(resultSet.getString("first_name"));
        passenger.setLastName(resultSet.getString("last_name"));
        passenger.setPhoneNumber(resultSet.getString("phone_number"));
        passenger.setEmail(resultSet.getString("email"));
        passenger.setCitizenshipCountry(
                FlightRepository.mapCountry(
                        resultSet, "passenger_country_"
                )
        );

        Ticket ticket = new Ticket();
        ticket.setTicketId(UUID.fromString(resultSet.getString("ticket_id")));
        ticket.setPassenger(passenger);
        ticket.setFlight(FlightRepository.mapFlight(resultSet));
        ticket.setSeatNumber(resultSet.getString("seat_number"));
        ticket.setTravelClass(resultSet.getString("travel_class"));
        ticket.setPrice(resultSet.getBigDecimal("price"));
        ticket.setPurchaseDate(
                FlightRepository.readInstant(resultSet, "purchase_date")
        );
        ticket.setStatus(resultSet.getString("ticket_status"));

        return ticket;
    }
    public List<Ticket> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY tk.ticket_id LIMIT ? OFFSET ?", (resultSet, rowNumber) -> mapTicket(resultSet), size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM tickets", Long.class);
        return count == null ? 0 : count;
    }
}
