package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Airport;
import pl.lotnisko.backend.model.Country;

import java.sql.Statement;
import java.util.List;

@Repository
public class AirportSqlRepository {

    private final JdbcTemplate jdbcTemplate;

    public AirportSqlRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT a.airport_id, a.iata_code, a.icao_code,
                   a.name AS airport_name, a.city,
                   c.country_code, c.name AS country_name, c.phone_prefix
            FROM airports a
            JOIN countries c ON c.country_code = a.country_code
            """;

    private final RowMapper<Airport> mapper = (wynik, numerWiersza) -> {
        Country kraj = new Country();
        kraj.setCountryCode(wynik.getString("country_code"));
        kraj.setName(wynik.getString("country_name"));
        kraj.setPhonePrefix(wynik.getString("phone_prefix"));

        Airport lotnisko = new Airport();
        lotnisko.setAirportId(wynik.getInt("airport_id"));
        lotnisko.setIataCode(wynik.getString("iata_code"));
        lotnisko.setIcaoCode(wynik.getString("icao_code"));
        lotnisko.setName(wynik.getString("airport_name"));
        lotnisko.setCity(wynik.getString("city"));
        lotnisko.setCountry(kraj);
        return lotnisko;
    };

    public List<Airport> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Airport save(Airport lotnisko) {
        if (lotnisko.getAirportId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Przy dodawaniu nie podawaj airportId"
            );
        }

        if (lotnisko.getCountry() == null
                || lotnisko.getCountry().getCountryCode() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj country.countryCode"
            );
        }

        String kodKraju = lotnisko.getCountry().getCountryCode();

        Integer liczba = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM countries WHERE country_code = ?",
                Integer.class,
                kodKraju
        );

        if (liczba == null || liczba == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie istnieje wskazany kraj"
            );
        }

        if (lotnisko.getIataCode() == null
                || !lotnisko.getIataCode().matches("[A-Z]{3}")
                || lotnisko.getIcaoCode() == null
                || !lotnisko.getIcaoCode().matches("[A-Z]{4}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Podaj IATA jako 3 i ICAO jako 4 wielkie litery"
            );
        }

        if (lotnisko.getName() == null || lotnisko.getName().isBlank()
                || lotnisko.getCity() == null || lotnisko.getCity().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj nazwę lotniska i miasto"
            );
        }

        String sql = """
                INSERT INTO airports (iata_code, icao_code, name, city, country_code)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        jdbcTemplate.update(polaczenie -> {
            var zapytanie = polaczenie.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            zapytanie.setString(1, lotnisko.getIataCode());
            zapytanie.setString(2, lotnisko.getIcaoCode());
            zapytanie.setString(3, lotnisko.getName());
            zapytanie.setString(4, lotnisko.getCity());
            zapytanie.setString(5, kodKraju);
            return zapytanie;
        }, klucz);

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwróciła ID lotniska");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE a.airport_id = ?",
                mapper,
                id.intValue()
        );
    }
}