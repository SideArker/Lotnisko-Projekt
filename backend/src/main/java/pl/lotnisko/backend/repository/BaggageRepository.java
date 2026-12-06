package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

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
        ticket.setTicketId(
                TicketRepository.readUuid(resultSet.getObject("ticket_id"))
        );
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

    @Transactional
    public Baggage save(Baggage baggage) {
        if (baggage.getBaggageId() != null) {
            badRequest("Do not provide baggageId");
        }

        if (baggage.getTicket() == null
                || baggage.getTicket().getTicketId() == null) {
            badRequest("Provide ticket.ticketId");
        }

        if (baggage.getTagNumber() == null
                || baggage.getTagNumber().isBlank()
                || baggage.getTagNumber().length() > 255) {
            badRequest("Provide a baggage tag number of up to 255 characters");
        }

        if (baggage.getWeightKg() == null
                || baggage.getWeightKg().signum() <= 0
                || baggage.getWeightKg().compareTo(
                new BigDecimal("999.99")) > 0) {
            badRequest("Weight must be positive and must not exceed 999.99 kg");
        }

        try {
            baggage.setWeightKg(
                    baggage.getWeightKg().setScale(2, RoundingMode.UNNECESSARY)
            );
        } catch (ArithmeticException exception) {
            badRequest("Weight must have no more than 2 decimal places");
        }

        if (baggage.getBaggageType() == null) {
            baggage.setBaggageType("checked");
        }

        if (!List.of("checked", "cabin", "special")
                .contains(baggage.getBaggageType())) {
            badRequest("Invalid baggage type");
        }

        if (baggage.getStatus() == null) {
            baggage.setStatus("registered");
        }

        if (!List.of(
                "registered", "loaded", "in_transit", "arrived", "lost"
        ).contains(baggage.getStatus())) {
            badRequest("Invalid baggage status");
        }

        String idColumnType = jdbcTemplate.queryForObject(
                """
                SELECT DATA_TYPE FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'tickets'
                  AND COLUMN_NAME = 'ticket_id'
                """,
                String.class
        );

        if (idColumnType == null || !List.of(
                "uuid", "binary", "varbinary", "char", "varchar"
        ).contains(idColumnType)) {
            throw new IllegalStateException(
                    "Unsupported ticket ID column type: " + idColumnType
            );
        }

        UUID ticketId = baggage.getTicket().getTicketId();
        Object databaseId = TicketRepository.toDatabaseId(ticketId, idColumnType);

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tickets WHERE ticket_id = ?",
                Integer.class,
                databaseId
        );

        if (count == null || count == 0) {
            badRequest("The specified ticket does not exist");
        }

        String sql = """
                INSERT INTO baggage
                    (ticket_id, tag_number, weight_kg, baggage_type, status)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                if (databaseId instanceof byte[] bytes) {
                    statement.setBytes(1, bytes);
                } else {
                    statement.setString(1, databaseId.toString());
                }

                statement.setString(2, baggage.getTagNumber());
                statement.setBigDecimal(3, baggage.getWeightKg());
                statement.setString(4, baggage.getBaggageType());
                statement.setString(5, baggage.getStatus());

                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This baggage tag number is already in use",
                    exception
            );
        }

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

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}