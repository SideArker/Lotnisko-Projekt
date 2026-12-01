package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Aircraft;

import java.sql.Statement;
import java.util.List;

@Repository
public class AircraftRepository {

    private final JdbcTemplate jdbcTemplate;

    public AircraftRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT s.aircraft_id, s.model, s.registration, s.seats,
            """ + AirlineRepository.KOLUMNY + """
             FROM aircraft s
             JOIN airlines a ON a.airline_id = s.airline_id
             JOIN countries c ON c.country_code = a.country_code
            """;

    private final RowMapper<Aircraft> mapper = (wynik, numerWiersza) -> {
        Aircraft samolot = new Aircraft();
        samolot.setAircraftId(wynik.getInt("aircraft_id"));
        samolot.setModel(wynik.getString("model"));
        samolot.setRegistration(wynik.getString("registration"));
        samolot.setSeats(wynik.getInt("seats"));
        samolot.setAirline(
                AirlineRepository.MAPPER.mapRow(wynik, numerWiersza)
        );
        return samolot;
    };

    public List<Aircraft> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Aircraft save(Aircraft samolot) {
        if (samolot.getAircraftId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie podawaj aircraftId"
            );
        }

        if (samolot.getAirline() == null
                || samolot.getAirline().getAirlineId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj airline.airlineId"
            );
        }

        Integer liniaId = samolot.getAirline().getAirlineId();

        Integer liczba = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM airlines WHERE airline_id = ?",
                Integer.class, liniaId
        );

        if (liczba == null || liczba == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie istnieje wskazana linia"
            );
        }

        if (samolot.getSeats() == null || samolot.getSeats() <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Liczba miejsc musi być dodatnia"
            );
        }

        if (samolot.getModel() == null || samolot.getModel().isBlank()
                || samolot.getRegistration() == null
                || samolot.getRegistration().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Podaj model i rejestrację"
            );
        }

        String sql = """
                INSERT INTO aircraft (airline_id, model, registration, seats)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        jdbcTemplate.update(polaczenie -> {
            var zapytanie = polaczenie.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            zapytanie.setInt(1, liniaId);
            zapytanie.setString(2, samolot.getModel());
            zapytanie.setString(3, samolot.getRegistration());
            zapytanie.setInt(4, samolot.getSeats());
            return zapytanie;
        }, klucz);

        Number id = klucz.getKey();
        if (id == null) {
            throw new IllegalStateException("Baza nie zwróciła ID samolotu");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE s.aircraft_id = ?", mapper, id.intValue()
        );
    }
}