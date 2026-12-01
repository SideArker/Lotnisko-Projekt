package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.model.Country;

import java.util.List;

@Repository
public class CountrySqlRepository {

    private final JdbcTemplate jdbcTemplate;

    public CountrySqlRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Country> findAll() {
        String sql = """
                SELECT country_code, name, phone_prefix
                FROM countries
                """;

        return jdbcTemplate.query(sql, (wynik, numerWiersza) -> {
            Country kraj = new Country();
            kraj.setCountryCode(wynik.getString("country_code"));
            kraj.setName(wynik.getString("name"));
            kraj.setPhonePrefix(wynik.getString("phone_prefix"));
            return kraj;
        });
    }

    public Country save(Country kraj) {
        String sql = """
            INSERT INTO countries (country_code, name, phone_prefix)
            VALUES (?, ?, ?)
            ON DUPLICATE KEY UPDATE name = ?, phone_prefix = ?
            """;

        jdbcTemplate.update(
                sql,
                kraj.getCountryCode(),
                kraj.getName(),
                kraj.getPhonePrefix(),
                kraj.getName(),
                kraj.getPhonePrefix()
        );

        return kraj;
    }
}