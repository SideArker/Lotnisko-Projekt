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

    private final RowMapper<LoyaltyProgram> mapper = (wynik, numer) -> {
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

        LoyaltyProgram karta = new LoyaltyProgram();
        karta.setLoyaltyId(wynik.getInt("loyalty_id"));
        karta.setPoints(wynik.getInt("points"));
        karta.setCardNumber(wynik.getString("card_number"));
        karta.setPassenger(pasazer);

        return karta;
    };

    public List<LoyaltyProgram> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    @Transactional
    public LoyaltyProgram save(LoyaltyProgram karta) {
        if (karta.getLoyaltyId() != null) {
            blad("Nie podawaj loyaltyId");
        }

        if (karta.getPassenger() == null
                || karta.getPassenger().getPassengerId() == null) {
            blad("Podaj passenger.passengerId");
        }

        if (karta.getCardNumber() == null
                || karta.getCardNumber().isBlank()
                || karta.getCardNumber().length() > 255) {
            blad("Podaj numer karty do 255 znakow");
        }

        if (karta.getPoints() == null) {
            karta.setPoints(0);
        }

        if (karta.getPoints() < 0) {
            blad("Liczba punktow nie moze byc ujemna");
        }

        Integer pasazerId = karta.getPassenger().getPassengerId();

        Integer liczba = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM passengers WHERE passenger_id = ?",
                Integer.class,
                pasazerId
        );

        if (liczba == null || liczba == 0) {
            blad("Nie istnieje wskazany pasazer");
        }

        String sql = """
                INSERT INTO loyalty_program (passenger_id, points, card_number)
                VALUES (?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                zapytanie.setInt(1, pasazerId);
                zapytanie.setInt(2, karta.getPoints());
                zapytanie.setString(3, karta.getCardNumber());

                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pasazer ma juz karte albo numer karty jest zajety",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID karty");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE lp.loyalty_id = ?",
                mapper,
                id.intValue()
        );
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, opis);
    }
}