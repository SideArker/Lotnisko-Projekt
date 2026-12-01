package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.model.Passenger;
import pl.lotnisko.backend.model.Ticket;

import java.nio.ByteBuffer;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public class TicketRepository {

    private final JdbcTemplate jdbcTemplate;

    public TicketRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT =
            "SELECT " + FlightRepository.KOLUMNY + """
            , tk.ticket_id, tk.seat_number, tk.travel_class, tk.price,
              tk.purchase_date, tk.status AS ticket_status,
              p.passenger_id, p.first_name, p.last_name,
              p.phone_number, p.email,
              pc.country_code AS passenger_country_code,
              pc.name AS passenger_country_name,
              pc.phone_prefix AS passenger_country_phone
            """ + FlightRepository.TABELE + """
             JOIN tickets tk ON tk.flight_id = f.flight_id
             JOIN passengers p ON p.passenger_id = tk.passenger_id
             JOIN countries pc ON pc.country_code = p.citizenship_country_code
            """;

    public List<Ticket> findAll() {
        return jdbcTemplate.query(
                SELECT,
                (wynik, numer) -> odczytajBilet(wynik)
        );
    }

    public Optional<Ticket> findById(UUID id) {
        Object parametr = parametrId(id, typId());

        return jdbcTemplate.query(
                SELECT + " WHERE tk.ticket_id = ?",
                (wynik, numer) -> odczytajBilet(wynik),
                parametr
        ).stream().findFirst();
    }

    public boolean existsByFlight_FlightIdAndSeatNumber(
            Integer lotId, String miejsce
    ) {
        return istnieje(
                """
                SELECT COUNT(*) FROM tickets
                WHERE flight_id = ? AND seat_number = ?
                """,
                lotId,
                miejsce
        );
    }

    public boolean existsByFlightAndPassenger(
            Integer lotId, Integer pasazerId
    ) {
        return istnieje(
                """
                SELECT COUNT(*) FROM tickets
                WHERE flight_id = ? AND passenger_id = ?
                """,
                lotId,
                pasazerId
        );
    }

    public long countActiveByFlight(Integer lotId) {
        Long liczba = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM tickets
                WHERE flight_id = ?
                  AND (status IS NULL OR status <> 'cancelled')
                """,
                Long.class,
                lotId
        );

        return liczba == null ? 0 : liczba;
    }

    public Ticket save(Ticket bilet) {
        if (bilet.getTicketId() != null) {
            throw new IllegalArgumentException(
                    "Ta metoda tworzy tylko nowe bilety"
            );
        }

        UUID id = UUID.randomUUID();
        String typ = typId();

        String sql = """
                INSERT INTO tickets (
                    ticket_id, passenger_id, flight_id, seat_number,
                    travel_class, price, purchase_date, status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(sql);

                Object parametr = parametrId(id, typ);

                if (parametr instanceof byte[] bajty) {
                    zapytanie.setBytes(1, bajty);
                } else {
                    zapytanie.setString(1, parametr.toString());
                }

                zapytanie.setInt(
                        2, bilet.getPassenger().getPassengerId()
                );
                zapytanie.setInt(
                        3, bilet.getFlight().getFlightId()
                );
                zapytanie.setString(4, bilet.getSeatNumber());
                zapytanie.setString(5, bilet.getTravelClass());
                zapytanie.setBigDecimal(6, bilet.getPrice());

                FlightRepository.ustawCzas(
                        zapytanie, 7, bilet.getPurchaseDate()
                );

                zapytanie.setString(8, bilet.getStatus());
                return zapytanie;
            });
        } catch (DuplicateKeyException blad) {
            throw new ConflictException(
                    "Miejsce lub pasazer jest juz przypisany do tego lotu"
            );
        }

        bilet.setTicketId(id);
        return bilet;
    }

    private boolean istnieje(String sql, Object... parametry) {
        Integer liczba = jdbcTemplate.queryForObject(
                sql, Integer.class, parametry
        );

        return liczba != null && liczba > 0;
    }

    private String typId() {
        String typ = jdbcTemplate.queryForObject(
                """
                SELECT DATA_TYPE FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE()
                  AND TABLE_NAME = 'tickets'
                  AND COLUMN_NAME = 'ticket_id'
                """,
                String.class
        );

        if (typ == null || !List.of(
                "uuid", "binary", "varbinary", "char", "varchar"
        ).contains(typ)) {
            throw new IllegalStateException(
                    "Oczekiwano UUID w tickets.ticket_id, zastano: " + typ
            );
        }

        return typ;
    }

    static Object parametrId(UUID id, String typ) {
        if (typ.equals("binary") || typ.equals("varbinary")) {
            return ByteBuffer.allocate(16)
                    .putLong(id.getMostSignificantBits())
                    .putLong(id.getLeastSignificantBits())
                    .array();
        }

        return id.toString();
    }

    static UUID odczytajId(Object wartosc) {
        if (wartosc instanceof UUID id) {
            return id;
        }

        if (wartosc instanceof byte[] bajty) {
            if (bajty.length != 16) {
                throw new IllegalStateException(
                        "Niepoprawna dlugosc UUID"
                );
            }

            ByteBuffer bufor = ByteBuffer.wrap(bajty);
            return new UUID(bufor.getLong(), bufor.getLong());
        }

        return UUID.fromString(wartosc.toString());
    }

    private static Ticket odczytajBilet(
            ResultSet wynik
    ) throws SQLException {
        Passenger pasazer = new Passenger();
        pasazer.setPassengerId(wynik.getInt("passenger_id"));
        pasazer.setFirstName(wynik.getString("first_name"));
        pasazer.setLastName(wynik.getString("last_name"));
        pasazer.setPhoneNumber(wynik.getString("phone_number"));
        pasazer.setEmail(wynik.getString("email"));
        pasazer.setCitizenshipCountry(
                FlightRepository.odczytajKraj(
                        wynik, "passenger_country_"
                )
        );

        Ticket bilet = new Ticket();
        bilet.setTicketId(
                odczytajId(wynik.getObject("ticket_id"))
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

        return bilet;
    }
}