package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Country;

import java.util.List;
import java.util.Optional;

@Repository
public class CountryRepository {

    private final JdbcTemplate jdbcTemplate;

    public CountryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT country_code, name, phone_prefix
            FROM countries
            """;

    private final RowMapper<Country> mapper = (resultSet, rowNumber) -> {
        Country country = new Country();
        country.setCountryCode(resultSet.getString("country_code"));
        country.setName(resultSet.getString("name"));
        country.setPhonePrefix(resultSet.getString("phone_prefix"));
        return country;
    };

    public List<Country> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Optional<Country> findById(String countryCode) {
        return jdbcTemplate.query(
                SELECT + " WHERE country_code = ?",
                mapper,
                countryCode
        ).stream().findFirst();
    }

    public Country save(Country country) {
        String sql = """
                INSERT INTO countries (country_code, name, phone_prefix)
                VALUES (?, ?, ?)
                ON DUPLICATE KEY UPDATE name = ?, phone_prefix = ?
                """;

        jdbcTemplate.update(
                sql,
                country.getCountryCode(),
                country.getName(),
                country.getPhonePrefix(),
                country.getName(),
                country.getPhonePrefix()
        );

        return country;
    }
}