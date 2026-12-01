package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.model.Passenger;

import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class PassengerRepository {

    private final JdbcTemplate jdbcTemplate;

    public PassengerRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT p.passenger_id, p.first_name, p.last_name,
                   p.phone_number, p.email,
                   c.country_code, c.name AS country_name, c.phone_prefix
            FROM passengers p
            JOIN countries c ON c.country_code = p.citizenship_country_code
            """;

    private final RowMapper<Passenger> mapper = (wynik, numerWiersza) -> {
        Country kraj = new Country();
        kraj.setCountryCode(wynik.getString("country_code"));
        kraj.setName(wynik.getString("country_name"));
        kraj.setPhonePrefix(wynik.getString("phone_prefix"));

        Passenger pasazer = new Passenger();
        pasazer.setPassengerId(wynik.getInt("passenger_id"));
        pasazer.setFirstName(wynik.getString("first_name"));
        pasazer.setLastName(wynik.getString("last_name"));
        pasazer.setPhoneNumber(wynik.getString("phone_number"));
        pasazer.setEmail(wynik.getString("email"));
        pasazer.setCitizenshipCountry(kraj);
        return pasazer;
    };

    public List<Passenger> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    public Optional<Passenger> findById(Integer id) {
        return jdbcTemplate.query(
                SELECT + " WHERE p.passenger_id = ?", mapper, id
        ).stream().findFirst();
    }

    public Passenger save(Passenger pasazer) {
        if (pasazer.getPassengerId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie podawaj passengerId"
            );
        }

        if (pasazer.getCitizenshipCountry() == null
                || pasazer.getCitizenshipCountry().getCountryCode() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Podaj citizenshipCountry.countryCode"
            );
        }

        sprawdzTekst(pasazer.getFirstName(), 100, "imię");
        sprawdzTekst(pasazer.getLastName(), 100, "nazwisko");
        sprawdzTekst(pasazer.getPhoneNumber(), 20, "telefon");
        sprawdzTekst(pasazer.getEmail(), 255, "email");

        String kod = pasazer.getCitizenshipCountry().getCountryCode();

        Integer liczba = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM countries WHERE country_code = ?",
                Integer.class, kod
        );

        if (liczba == null || liczba == 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie istnieje wskazany kraj"
            );
        }

        String sql = """
                INSERT INTO passengers
                    (first_name, last_name, phone_number, email,
                     citizenship_country_code)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );
                zapytanie.setString(1, pasazer.getFirstName());
                zapytanie.setString(2, pasazer.getLastName());
                zapytanie.setString(3, pasazer.getPhoneNumber());
                zapytanie.setString(4, pasazer.getEmail());
                zapytanie.setString(5, kod);
                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ten email jest już używany", blad
            );
        }

        Number id = klucz.getKey();
        if (id == null) {
            throw new IllegalStateException("Baza nie zwróciła ID pasażera");
        }

        return findById(id.intValue()).orElseThrow(
                () -> new IllegalStateException("Nie odczytano zapisanego pasażera")
        );
    }

    private void sprawdzTekst(String tekst, int limit, String pole) {
        if (tekst == null || tekst.isBlank() || tekst.length() > limit) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Pole " + pole + " jest wymagane, maksymalnie " + limit + " znaków"
            );
        }
    }
}