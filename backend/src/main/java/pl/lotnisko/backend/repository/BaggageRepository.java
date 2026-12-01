package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.*;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;

@Repository
public class BaggageRepository {

    private final JdbcTemplate jdbcTemplate;

    public BaggageRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT =
            "SELECT " + FlightRepository.KOLUMNY + """
            , b.baggage_id, b.tag_number, b.weight_kg, b.baggage_type,
              b.status AS baggage_status,
              tk.ticket_id, tk.seat_number, tk.travel_class, tk.price,
              tk.purchase_date, tk.status AS ticket_status,
              p.passenger_id, p.first_name, p.last_name,
              p.phone_number, p.email,
              pc.country_code AS passenger_country_code,
              pc.name AS passenger_country_name,
              pc.phone_prefix AS passenger_country_phone
            """ + FlightRepository.TABELE + """
             JOIN tickets tk ON tk.flight_id = f.flight_id
             JOIN baggage b ON b.ticket_id = tk.ticket_id
             JOIN passengers p ON p.passenger_id = tk.passenger_id
             JOIN countries pc ON pc.country_code = p.citizenship_country_code
            """;

    private final RowMapper<Baggage> mapper = (wynik, numer) -> {
        Passenger pasazer = new Passenger();
        pasazer.setPassengerId(wynik.getInt("passenger_id"));
        pasazer.setFirstName(wynik.getString("first_name"));
        pasazer.setLastName(wynik.getString("last_name"));
        pasazer.setPhoneNumber(wynik.getString("phone_number"));
        pasazer.setEmail(wynik.getString("email"));
        pasazer.setCitizenshipCountry(
                FlightRepository.odczytajKraj(wynik, "passenger_country_")
        );

        Ticket bilet = new Ticket();
        bilet.setTicketId(
                TicketRepository.odczytajId(wynik.getObject("ticket_id"))
        );
        bilet.setPassenger(pasazer);
        bilet.setFlight(FlightRepository.odczytajLot(wynik));
        bilet.setSeatNumber(wynik.getString("seat_number"));
        bilet.setTravelClass(wynik.getString("travel_class"));
        bilet.setPrice(wynik.getBigDecimal("price"));
        bilet.setPurchaseDate(
                FlightRepository.odczytajCzas(wynik, "purchase_date")
        );
        bilet.setStatus(wynik.getString("ticket_status"));

        Baggage bagaz = new Baggage();
        bagaz.setBaggageId(wynik.getInt("baggage_id"));
        bagaz.setTagNumber(wynik.getString("tag_number"));
        bagaz.setWeightKg(wynik.getBigDecimal("weight_kg"));
        bagaz.setBaggageType(wynik.getString("baggage_type"));
        bagaz.setStatus(wynik.getString("baggage_status"));
        bagaz.setTicket(bilet);

        return bagaz;
    };

    public List<Baggage> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    @Transactional
    public Baggage save(Baggage bagaz) {
        if (bagaz.getBaggageId() != null) {
            blad("Nie podawaj baggageId");
        }

        if (bagaz.getTicket() == null
                || bagaz.getTicket().getTicketId() == null) {
            blad("Podaj ticket.ticketId");
        }

        if (bagaz.getTagNumber() == null
                || bagaz.getTagNumber().isBlank()
                || bagaz.getTagNumber().length() > 255) {
            blad("Podaj numer oznaczenia do 255 znakow");
        }

        if (bagaz.getWeightKg() == null
                || bagaz.getWeightKg().signum() <= 0
                || bagaz.getWeightKg().compareTo(
                new BigDecimal("999.99")) > 0) {
            blad("Waga musi byc dodatnia i nie wieksza niz 999.99 kg");
        }

        try {
            bagaz.setWeightKg(
                    bagaz.getWeightKg().setScale(2, RoundingMode.UNNECESSARY)
            );
        } catch (ArithmeticException blad) {
            blad("Waga moze miec maksymalnie 2 miejsca po przecinku");
        }

        if (bagaz.getBaggageType() == null) {
            bagaz.setBaggageType("checked");
        }

        if (!List.of("checked", "cabin", "special")
                .contains(bagaz.getBaggageType())) {
            blad("Niepoprawny typ bagazu");
        }

        if (bagaz.getStatus() == null) {
            bagaz.setStatus("registered");
        }

        if (!List.of(
                "registered", "loaded", "in_transit", "arrived", "lost"
        ).contains(bagaz.getStatus())) {
            blad("Niepoprawny status bagazu");
        }

        String typId = jdbcTemplate.queryForObject(
                """
                SELECT DATA_TYPE FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'tickets'
                  AND COLUMN_NAME = 'ticket_id'
                """,
                String.class
        );

        if (typId == null || !List.of(
                "uuid", "binary", "varbinary", "char", "varchar"
        ).contains(typId)) {
            throw new IllegalStateException(
                    "Nieobslugiwany typ ID biletu: " + typId
            );
        }

        UUID biletId = bagaz.getTicket().getTicketId();
        Object parametrId = TicketRepository.parametrId(biletId, typId);

        Integer liczba = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM tickets WHERE ticket_id = ?",
                Integer.class,
                parametrId
        );

        if (liczba == null || liczba == 0) {
            blad("Nie istnieje wskazany bilet");
        }

        String sql = """
                INSERT INTO baggage
                    (ticket_id, tag_number, weight_kg, baggage_type, status)
                VALUES (?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                if (parametrId instanceof byte[] bajty) {
                    zapytanie.setBytes(1, bajty);
                } else {
                    zapytanie.setString(1, parametrId.toString());
                }

                zapytanie.setString(2, bagaz.getTagNumber());
                zapytanie.setBigDecimal(3, bagaz.getWeightKg());
                zapytanie.setString(4, bagaz.getBaggageType());
                zapytanie.setString(5, bagaz.getStatus());

                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ten numer oznaczenia bagazu jest juz uzywany",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID bagazu");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE b.baggage_id = ?",
                mapper,
                id.intValue()
        );
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, opis);
    }
}