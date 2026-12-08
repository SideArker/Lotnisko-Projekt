package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.*;

import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import java.util.Optional;

@Repository
public class BaggageRepository {

    private final JdbcTemplate jdbcTemplate;

    public BaggageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT =
            "SELECT " + FlightRepository.COLUMNS + """
            , b.baggage_id, b.tag_number, b.weight_kg, b.baggage_type,
              b.status AS baggage_status,
              tk.ticket_id, tk.seat_number, tk.travel_class, tk.price,
              tk.purchase_date, tk.status AS ticket_status,
              p.passenger_id, p.first_name, p.last_name,
              p.phone_number, p.email,
              pc.country_code AS passenger_country_code,
              pc.name AS passenger_country_name,
              pc.phone_prefix AS passenger_country_phone
            """ + FlightRepository.FROM_CLAUSE + """
             JOIN tickets tk ON tk.flight_id = f.flight_id
             JOIN baggage b ON b.ticket_id = tk.ticket_id
             JOIN passengers p ON p.passenger_id = tk.passenger_id
             JOIN countries pc ON pc.country_code = p.citizenship_country_code
            """;

    private final RowMapper<Baggage> mapper = (resultSet, rowNumber) -> {
        Passenger passenger = new Passenger();
        passenger.setPassengerId(resultSet.getInt("passenger_id"));
        passenger.setFirstName(resultSet.getString("first_name"));
        passenger.setLastName(resultSet.getString("last_name"));
        passenger.setPhoneNumber(resultSet.getString("phone_number"));
        passenger.setEmail(resultSet.getString("email"));
        passenger.setCitizenshipCountry(
                FlightRepository.mapCountry(resultSet, "passenger_country_")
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

        Baggage baggage = new Baggage();
        baggage.setBaggageId(resultSet.getInt("baggage_id"));
        baggage.setTagNumber(resultSet.getString("tag_number"));
        baggage.setWeightKg(resultSet.getBigDecimal("weight_kg"));
        baggage.setBaggageType(resultSet.getString("baggage_type"));
        baggage.setStatus(resultSet.getString("baggage_status"));
        baggage.setTicket(ticket);

        return baggage;
    };

    public List<Baggage> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Baggage save(Baggage baggage) {
        String ticketId = baggage.getTicket().getTicketId().toString();

        String sql = """
                INSERT INTO baggage
                    (ticket_id, tag_number, weight_kg, baggage_type, status)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );

            statement.setString(1, ticketId);
            statement.setString(2, baggage.getTagNumber());
            statement.setBigDecimal(3, baggage.getWeightKg());
            statement.setString(4, baggage.getBaggageType());
            statement.setString(5, baggage.getStatus());

            return statement;
        }, keyHolder);


        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated baggage ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE b.baggage_id = ?",
                mapper,
                id.intValue()
        );
    }

    public List<Baggage> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY b.baggage_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM baggage", Long.class);
        return count == null ? 0 : count;
    }

    /**
     * Locks the ticket row so it cannot be cancelled while baggage is being added.
     * Returns empty when the ticket does not exist; a missing status is returned as an empty string.
     */
    public Optional<String> lockTicketStatus(String ticketId) {
        return jdbcTemplate.query(
                "SELECT COALESCE(status, '') AS status FROM tickets WHERE ticket_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getString("status"),
                ticketId
        ).stream().findFirst();
    }

    public Optional<Baggage> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE b.baggage_id = ?", mapper, id).stream().findFirst();
    }

    public boolean lockById(Integer id) {
        return !jdbcTemplate.query(
                "SELECT baggage_id FROM baggage WHERE baggage_id = ? FOR UPDATE",
                (resultSet, rowNumber) -> resultSet.getInt("baggage_id"), id).isEmpty();
    }

    public void updateStatus(Integer id, String status) {
        jdbcTemplate.update("UPDATE baggage SET status = ? WHERE baggage_id = ?", status, id);
    }
}
