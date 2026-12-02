package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Country;

import java.util.List;

@Repository
public class CountryRepository {

    private final JdbcTemplate jdbcTemplate;

    public CountryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Country> findAll() {
        String sql = """
                SELECT country_code, name, phone_prefix
                FROM countries
                """;

        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> {
            Country country = new Country();
            country.setCountryCode(resultSet.getString("country_code"));
            country.setName(resultSet.getString("name"));
            country.setPhonePrefix(resultSet.getString("phone_prefix"));
            return country;
        });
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