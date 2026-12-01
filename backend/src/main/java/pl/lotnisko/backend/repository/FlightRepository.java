package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.*;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

@Repository
public class FlightRepository {

    private final JdbcTemplate jdbcTemplate;

    public FlightRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    static final String KOLUMNY = """
            f.flight_id, f.flight_number, f.departure_time, f.arrival_time,
            f.actual_departure_time, f.actual_arrival_time,
            f.status AS flight_status,
            s.aircraft_id, s.model, s.registration, s.seats,
            a.airline_id, a.iata_code AS airline_iata,
            a.icao_code AS airline_icao,
            a.name AS airline_name, a.emergency_phone_number,
            c.country_code AS airline_country_code,
            c.name AS airline_country_name,
            c.phone_prefix AS airline_country_phone,
            o.airport_id AS origin_id, o.iata_code AS origin_iata,
            o.icao_code AS origin_icao, o.name AS origin_name,
            o.city AS origin_city,
            oc.country_code AS origin_country_code,
            oc.name AS origin_country_name,
            oc.phone_prefix AS origin_country_phone,
            d.airport_id AS destination_id,
            d.iata_code AS destination_iata,
            d.icao_code AS destination_icao,
            d.name AS destination_name, d.city AS destination_city,
            dc.country_code AS destination_country_code,
            dc.name AS destination_country_name,
            dc.phone_prefix AS destination_country_phone,
            g.gate_id, g.name AS gate_name, g.status AS gate_status,
            te.terminal_id, te.name AS terminal_name, te.terminal_type,
            te.status AS terminal_status
            """;

    static final String TABELE = """
             FROM flights f
             JOIN aircraft s ON s.aircraft_id = f.aircraft_id
             JOIN airlines a ON a.airline_id = s.airline_id
             JOIN countries c ON c.country_code = a.country_code
             JOIN airports o ON o.airport_id = f.origin_airport_id
             JOIN countries oc ON oc.country_code = o.country_code
             JOIN airports d ON d.airport_id = f.destination_airport_id
             JOIN countries dc ON dc.country_code = d.country_code
             LEFT JOIN gates g ON g.gate_id = f.gate_id
             LEFT JOIN terminals te ON te.terminal_id = g.terminal_id
            """;

    private static final String SELECT = "SELECT " + KOLUMNY + TABELE;

    public List<Flight> findAll() {
        return jdbcTemplate.query(
                SELECT,
                (wynik, numer) -> odczytajLot(wynik)
        );
    }

    public Optional<Flight> findById(Integer id) {
        return jdbcTemplate.query(
                SELECT + " WHERE f.flight_id = ?",
                (wynik, numer) -> odczytajLot(wynik),
                id
        ).stream().findFirst();
    }

    public Optional<Flight> findByIdForUpdate(Integer id) {
        List<Integer> znalezione = jdbcTemplate.query(
                "SELECT flight_id FROM flights WHERE flight_id = ? FOR UPDATE",
                (wynik, numer) -> wynik.getInt(1),
                id
        );

        return znalezione.isEmpty() ? Optional.empty() : findById(id);
    }

    public Flight save(Flight lot) {
        if (lot.getFlightId() != null) {
            blad("Nie podawaj flightId przy dodawaniu");
        }

        if (lot.getAircraft() == null
                || lot.getAircraft().getAircraftId() == null
                || lot.getOriginAirport() == null
                || lot.getOriginAirport().getAirportId() == null
                || lot.getDestinationAirport() == null
                || lot.getDestinationAirport().getAirportId() == null) {
            blad("Podaj samolot oraz lotniska wylotu i przylotu");
        }

        Integer samolot = lot.getAircraft().getAircraftId();
        Integer poczatek = lot.getOriginAirport().getAirportId();
        Integer koniec = lot.getDestinationAirport().getAirportId();

        if (poczatek.equals(koniec)) {
            blad("Lotniska wylotu i przylotu musza byc rozne");
        }

        if (lot.getFlightNumber() == null
                || lot.getFlightNumber().isBlank()
                || lot.getFlightNumber().length() > 10) {
            blad("Podaj numer lotu do 10 znakow");
        }

        if (lot.getDepartureTime() == null
                || lot.getArrivalTime() == null
                || !lot.getArrivalTime().isAfter(lot.getDepartureTime())) {
            blad("Przylot musi byc pozniej niz odlot");
        }

        if (lot.getActualDepartureTime() != null
                && lot.getActualArrivalTime() != null
                && lot.getActualArrivalTime()
                .isBefore(lot.getActualDepartureTime())) {
            blad("Rzeczywisty przylot nie moze byc przed odlotem");
        }

        if (lot.getStatus() == null) {
            lot.setStatus("scheduled");
        }

        if (!List.of(
                "scheduled", "boarding", "departed", "arrived",
                "delayed", "cancelled", "diverted"
        ).contains(lot.getStatus())) {
            blad("Niepoprawny status lotu");
        }

        sprawdzIstnienie(
                "SELECT COUNT(*) FROM aircraft WHERE aircraft_id = ?",
                samolot,
                "samolot"
        );

        sprawdzIstnienie(
                "SELECT COUNT(*) FROM airports WHERE airport_id = ?",
                poczatek,
                "lotnisko wylotu"
        );

        sprawdzIstnienie(
                "SELECT COUNT(*) FROM airports WHERE airport_id = ?",
                koniec,
                "lotnisko przylotu"
        );

        Integer bramka = lot.getGate() == null
                ? null : lot.getGate().getGateId();

        if (lot.getGate() != null && bramka == null) {
            blad("Podaj gateId albo gate: null");
        }

        if (bramka != null) {
            sprawdzIstnienie(
                    "SELECT COUNT(*) FROM gates WHERE gate_id = ?",
                    bramka,
                    "bramka"
            );
        }

        String sql = """
                INSERT INTO flights (
                    aircraft_id, flight_number, origin_airport_id,
                    destination_airport_id, departure_time, arrival_time,
                    actual_departure_time, actual_arrival_time, status, gate_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                PreparedStatement zapytanie = polaczenie.prepareStatement(
                        sql,
                        Statement.RETURN_GENERATED_KEYS
                );

                zapytanie.setInt(1, samolot);
                zapytanie.setString(2, lot.getFlightNumber());
                zapytanie.setInt(3, poczatek);
                zapytanie.setInt(4, koniec);
                ustawCzas(zapytanie, 5, lot.getDepartureTime());
                ustawCzas(zapytanie, 6, lot.getArrivalTime());
                ustawCzas(zapytanie, 7, lot.getActualDepartureTime());
                ustawCzas(zapytanie, 8, lot.getActualArrivalTime());
                zapytanie.setString(9, lot.getStatus());

                if (bramka == null) {
                    zapytanie.setNull(10, Types.INTEGER);
                } else {
                    zapytanie.setInt(10, bramka);
                }

                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Lot o tym numerze i czasie juz istnieje",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID lotu");
        }

        return findById(id.intValue()).orElseThrow();
    }

    static Flight odczytajLot(ResultSet wynik) throws SQLException {
        Airline linia = new Airline();
        linia.setAirlineId(wynik.getInt("airline_id"));
        linia.setIataCode(wynik.getString("airline_iata"));
        linia.setIcaoCode(wynik.getString("airline_icao"));
        linia.setName(wynik.getString("airline_name"));
        linia.setEmergencyPhoneNumber(
                wynik.getString("emergency_phone_number")
        );
        linia.setCountry(odczytajKraj(wynik, "airline_country_"));

        Aircraft samolot = new Aircraft();
        samolot.setAircraftId(wynik.getInt("aircraft_id"));
        samolot.setModel(wynik.getString("model"));
        samolot.setRegistration(wynik.getString("registration"));
        samolot.setSeats(wynik.getInt("seats"));
        samolot.setAirline(linia);

        Flight lot = new Flight();
        lot.setFlightId(wynik.getInt("flight_id"));
        lot.setFlightNumber(wynik.getString("flight_number"));
        lot.setAircraft(samolot);
        lot.setOriginAirport(odczytajLotnisko(wynik, "origin_"));
        lot.setDestinationAirport(odczytajLotnisko(wynik, "destination_"));
        lot.setDepartureTime(odczytajCzas(wynik, "departure_time"));
        lot.setArrivalTime(odczytajCzas(wynik, "arrival_time"));
        lot.setActualDepartureTime(
                odczytajCzas(wynik, "actual_departure_time")
        );
        lot.setActualArrivalTime(
                odczytajCzas(wynik, "actual_arrival_time")
        );
        lot.setStatus(wynik.getString("flight_status"));

        Integer bramkaId = wynik.getObject("gate_id", Integer.class);

        if (bramkaId != null) {
            Terminal terminal = new Terminal();
            terminal.setTerminalId(wynik.getInt("terminal_id"));
            terminal.setName(wynik.getString("terminal_name"));
            terminal.setTerminalType(wynik.getString("terminal_type"));
            terminal.setStatus(wynik.getString("terminal_status"));

            Gate bramka = new Gate();
            bramka.setGateId(bramkaId);
            bramka.setName(wynik.getString("gate_name"));
            bramka.setStatus(wynik.getString("gate_status"));
            bramka.setTerminal(terminal);

            lot.setGate(bramka);
        }

        return lot;
    }

    static Country odczytajKraj(
            ResultSet wynik, String prefiks
    ) throws SQLException {
        Country kraj = new Country();
        kraj.setCountryCode(wynik.getString(prefiks + "code"));
        kraj.setName(wynik.getString(prefiks + "name"));
        kraj.setPhonePrefix(wynik.getString(prefiks + "phone"));
        return kraj;
    }

    private static Airport odczytajLotnisko(
            ResultSet wynik, String prefiks
    ) throws SQLException {
        Airport lotnisko = new Airport();
        lotnisko.setAirportId(wynik.getInt(prefiks + "id"));
        lotnisko.setIataCode(wynik.getString(prefiks + "iata"));
        lotnisko.setIcaoCode(wynik.getString(prefiks + "icao"));
        lotnisko.setName(wynik.getString(prefiks + "name"));
        lotnisko.setCity(wynik.getString(prefiks + "city"));
        lotnisko.setCountry(
                odczytajKraj(wynik, prefiks + "country_")
        );
        return lotnisko;
    }

    static Instant odczytajCzas(
            ResultSet wynik, String kolumna
    ) throws SQLException {
        LocalDateTime czas = wynik.getObject(
                kolumna, LocalDateTime.class
        );

        return czas == null ? null : czas.toInstant(ZoneOffset.UTC);
    }

    static void ustawCzas(
            PreparedStatement zapytanie, int pozycja, Instant czas
    ) throws SQLException {
        if (czas == null) {
            zapytanie.setNull(pozycja, Types.TIMESTAMP);
        } else {
            zapytanie.setObject(
                    pozycja,
                    LocalDateTime.ofInstant(czas, ZoneOffset.UTC)
            );
        }
    }

    private void sprawdzIstnienie(
            String sql, Integer id, String opis
    ) {
        Integer liczba = jdbcTemplate.queryForObject(
                sql, Integer.class, id
        );

        if (liczba == null || liczba == 0) {
            blad("Nie istnieje wskazany obiekt: " + opis);
        }
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, opis
        );
    }
}