package pl.lotnisko.backend.repository;

import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.model.LoungeAccess;
import pl.lotnisko.backend.model.Passenger;

import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

@Repository
public class LoungeAccessRepository {

    private final JdbcTemplate jdbcTemplate;

    public LoungeAccessRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT = """
            SELECT la.access_id, la.access_type, la.valid_from, la.valid_until,
                   p.passenger_id, p.first_name, p.last_name,
                   p.phone_number, p.email,
                   c.country_code, c.name AS country_name, c.phone_prefix
            FROM lounge_access la
            JOIN passengers p ON p.passenger_id = la.passenger_id
            JOIN countries c ON c.country_code = p.citizenship_country_code
            """;

    private final RowMapper<LoungeAccess> mapper = (wynik, numer) -> {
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

        LoungeAccess dostep = new LoungeAccess();
        dostep.setAccessId(wynik.getInt("access_id"));
        dostep.setAccessType(wynik.getString("access_type"));
        dostep.setValidFrom(wynik.getObject("valid_from", LocalDate.class));
        dostep.setValidUntil(wynik.getObject("valid_until", LocalDate.class));
        dostep.setPassenger(pasazer);

        return dostep;
    };

    public List<LoungeAccess> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeAccess save(LoungeAccess dostep) {
        if (dostep.getAccessId() != null) {
            blad("Nie podawaj accessId");
        }

        if (dostep.getPassenger() == null
                || dostep.getPassenger().getPassengerId() == null) {
            blad("Podaj passenger.passengerId");
        }

        if (dostep.getValidFrom() == null
                || dostep.getValidUntil() == null
                || dostep.getValidUntil().isBefore(dostep.getValidFrom())) {
            blad("Podaj poprawny okres waznosci");
        }

        if (dostep.getAccessType() == null) {
            dostep.setAccessType("loyalty");
        }

        if (!List.of("loyalty", "business_class", "paid", "other")
                .contains(dostep.getAccessType())) {
            blad("Niepoprawny typ dostepu");
        }

        Integer pasazerId = dostep.getPassenger().getPassengerId();

        List<Integer> znalezieni = jdbcTemplate.query(
                """
                SELECT passenger_id FROM passengers
                WHERE passenger_id = ? FOR UPDATE
                """,
                (wynik, numer) -> wynik.getInt("passenger_id"),
                pasazerId
        );

        if (znalezieni.isEmpty()) {
            blad("Nie istnieje wskazany pasazer");
        }

        Integer kolizje = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM lounge_access
                WHERE passenger_id = ?
                  AND valid_from <= ?
                  AND valid_until >= ?
                """,
                Integer.class,
                pasazerId,
                dostep.getValidUntil(),
                dostep.getValidFrom()
        );

        if (kolizje != null && kolizje > 0) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Okres dostepu naklada sie na inne uprawnienie pasazera"
            );
        }

        String sql = """
                INSERT INTO lounge_access
                    (passenger_id, access_type, valid_from, valid_until)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        jdbcTemplate.update(polaczenie -> {
            var zapytanie = polaczenie.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );

            zapytanie.setInt(1, pasazerId);
            zapytanie.setString(2, dostep.getAccessType());
            zapytanie.setObject(3, dostep.getValidFrom());
            zapytanie.setObject(4, dostep.getValidUntil());

            return zapytanie;
        }, klucz);

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID dostepu");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE la.access_id = ?",
                mapper,
                id.intValue()
        );
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, opis);
    }
}