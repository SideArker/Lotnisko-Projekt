package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.model.LoyaltyProgram;
import pl.lotnisko.backend.model.Passenger;

import java.sql.Statement;
import java.util.List;

@Repository
public class LoyaltyProgramRepository {

    private final JdbcTemplate jdbcTemplate;

    public LoyaltyProgramRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT lp.loyalty_id, lp.points, lp.card_number,
                   p.passenger_id, p.first_name, p.last_name,
                   p.phone_number, p.email,
                   c.country_code, c.name AS country_name, c.phone_prefix
            FROM loyalty_program lp
            JOIN passengers p ON p.passenger_id = lp.passenger_id
            JOIN countries c ON c.country_code = p.citizenship_country_code
            """;

    private final RowMapper<LoyaltyProgram> mapper = (resultSet, rowNumber) -> {
        Country country = new Country();
        country.setCountryCode(resultSet.getString("country_code"));
        country.setName(resultSet.getString("country_name"));
        country.setPhonePrefix(resultSet.getString("phone_prefix"));

        Passenger passenger = new Passenger();
        passenger.setPassengerId(resultSet.getInt("passenger_id"));
        passenger.setFirstName(resultSet.getString("first_name"));
        passenger.setLastName(resultSet.getString("last_name"));
        passenger.setPhoneNumber(resultSet.getString("phone_number"));
        passenger.setEmail(resultSet.getString("email"));
        passenger.setCitizenshipCountry(country);

        LoyaltyProgram card = new LoyaltyProgram();
        card.setLoyaltyId(resultSet.getInt("loyalty_id"));
        card.setPoints(resultSet.getInt("points"));
        card.setCardNumber(resultSet.getString("card_number"));
        card.setPassenger(passenger);

        return card;
    };

    public List<LoyaltyProgram> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    @Transactional
    public LoyaltyProgram save(LoyaltyProgram card) {
        if (card.getLoyaltyId() != null) {
            badRequest("Do not provide loyaltyId");
        }

        if (card.getPassenger() == null
                || card.getPassenger().getPassengerId() == null) {
            badRequest("Provide passenger.passengerId");
        }

        if (card.getCardNumber() == null
                || card.getCardNumber().isBlank()
                || card.getCardNumber().length() > 255) {
            badRequest("Provide a card number of up to 255 characters");
        }

        if (card.getPoints() == null) {
            card.setPoints(0);
        }

        if (card.getPoints() < 0) {
            badRequest("Points must not be negative");
        }

        Integer passengerId = card.getPassenger().getPassengerId();

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM passengers WHERE passenger_id = ?",
                Integer.class,
                passengerId
        );

        if (count == null || count == 0) {
            badRequest("The specified passenger does not exist");
        }

        String sql = """
                INSERT INTO loyalty_program (passenger_id, points, card_number)
                VALUES (?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                statement.setInt(1, passengerId);
                statement.setInt(2, card.getPoints());
                statement.setString(3, card.getCardNumber());

                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "The passenger already has a card or the card number is already in use",
                    exception
            );
        }

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated loyalty card ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE lp.loyalty_id = ?",
                mapper,
                id.intValue()
        );
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}