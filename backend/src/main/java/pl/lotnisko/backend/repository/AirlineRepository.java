package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.model.Country;

import java.sql.Statement;
import java.util.List;

@Repository
public class AirlineRepository {

    private final JdbcTemplate jdbcTemplate;

    public AirlineRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    static final String KOLUMNY = """
            a.airline_id, a.iata_code, a.icao_code,
            a.name AS airline_name, a.emergency_phone_number,
            c.country_code, c.name AS country_name, c.phone_prefix
            """;

    static final RowMapper<Airline> MAPPER = (wynik, numerWiersza) -> {
        Country kraj = new Country();
        kraj.setCountryCode(wynik.getString("country_code"));
        kraj.setName(wynik.getString("country_name"));
        kraj.setPhonePrefix(wynik.getString("phone_prefix"));

        Airline linia = new Airline();
        linia.setAirlineId(wynik.getInt("airline_id"));
        linia.setIataCode(wynik.getString("iata_code"));
        linia.setIcaoCode(wynik.getString("icao_code"));
        linia.setName(wynik.getString("airline_name"));
        linia.setEmergencyPhoneNumber(
                wynik.getString("emergency_phone_number")
        );
        linia.setCountry(kraj);
        return linia;
    };

    private static final String SELECT = "SELECT " + KOLUMNY + """
             FROM airlines a
             JOIN countries c ON c.country_code = a.country_code
            """;

    public List<Airline> findAll() {
        return jdbcTemplate.query(SELECT, MAPPER);
    }

    public Airline save(Airline linia) {
        if (linia.getAirlineId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie podawaj airlineId"
            );
        }

        if (linia.getCountry() == null
                || linia.getCountry().getCountryCode() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj country.countryCode"
            );
        }

        String kod = linia.getCountry().getCountryCode();

        Integer liczba = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM countries WHERE country_code = ?",
                Integer.class, kod
        );

        if (liczba == null || liczba == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie istnieje wskazany kraj"
            );
        }

        if (linia.getIataCode() == null
                || !linia.getIataCode().matches("[A-Z0-9]{2}")
                || linia.getIcaoCode() == null
                || !linia.getIcaoCode().matches("[A-Z]{3}")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "IATA: 2 wielkie litery lub cyfry; ICAO: 3 wielkie litery"
            );
        }

        if (linia.getName() == null || linia.getName().isBlank()
                || linia.getEmergencyPhoneNumber() == null
                || linia.getEmergencyPhoneNumber().isBlank()
                || linia.getEmergencyPhoneNumber().length() > 20) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Podaj nazwę i telefon o długości do 20 znaków"
            );
        }

        String sql = """
                INSERT INTO airlines
                    (iata_code, icao_code, name, emergency_phone_number, country_code)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        jdbcTemplate.update(polaczenie -> {
            var zapytanie = polaczenie.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            zapytanie.setString(1, linia.getIataCode());
            zapytanie.setString(2, linia.getIcaoCode());
            zapytanie.setString(3, linia.getName());
            zapytanie.setString(4, linia.getEmergencyPhoneNumber());
            zapytanie.setString(5, kod);
            return zapytanie;
        }, klucz);

        Number id = klucz.getKey();
        if (id == null) {
            throw new IllegalStateException("Baza nie zwróciła ID linii");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE a.airline_id = ?", MAPPER, id.intValue()
        );
    }
}