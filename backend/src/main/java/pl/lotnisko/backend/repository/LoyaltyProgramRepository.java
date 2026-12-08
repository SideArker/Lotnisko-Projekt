package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.model.LoyaltyProgram;
import pl.lotnisko.backend.model.Passenger;

import java.sql.Statement;
import java.util.List;
import java.util.Optional;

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

    public LoyaltyProgram save(LoyaltyProgram card) {
        Integer passengerId = card.getPassenger().getPassengerId();

        String sql = """
                INSERT INTO loyalty_program (passenger_id, points, card_number)
                VALUES (?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );

            statement.setInt(1, passengerId);
            statement.setInt(2, card.getPoints());
            statement.setString(3, card.getCardNumber());

            return statement;
        }, keyHolder);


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

    public List<LoyaltyProgram> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY lp.loyalty_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM loyalty_program", Long.class);
        return count == null ? 0 : count;
    }

    public boolean passengerExists(Integer id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM passengers WHERE passenger_id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public Optional<LoyaltyProgram> findById(Integer id) {
        return jdbcTemplate.query(SELECT + " WHERE lp.loyalty_id = ?", mapper, id).stream().findFirst();
    }

    /** Adds points atomically. Returns false when the card does not exist or the balance would drop below 0. */
    public boolean addPoints(Integer id, int points) {
        return jdbcTemplate.update(
                "UPDATE loyalty_program SET points = points + ? WHERE loyalty_id = ? AND points + ? >= 0",
                points, id, points) > 0;
    }
}
