package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.*;

import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Repository
public class FlightCrewRepository {

    private final JdbcTemplate jdbcTemplate;

    public FlightCrewRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT =
            "SELECT " + FlightRepository.KOLUMNY + """
            , fc.flight_crew_id, fc.role, fc.duty_start, fc.duty_end,
              fc.status AS crew_status,
              e.employee_id, e.first_name, e.last_name,
              e.`position`, e.phone_number AS employee_phone,
              e.email AS employee_email, e.date_of_birth, e.date_of_employment,
              ea.airline_id AS employee_airline_id,
              ea.iata_code AS employee_airline_iata,
              ea.icao_code AS employee_airline_icao,
              ea.name AS employee_airline_name,
              ea.emergency_phone_number AS employee_airline_phone,
              ec.country_code AS employee_country_code,
              ec.name AS employee_country_name,
              ec.phone_prefix AS employee_country_phone
            """ + FlightRepository.TABELE + """
             JOIN flight_crew fc ON fc.flight_id = f.flight_id
             JOIN employees e ON e.employee_id = fc.employee_id
             LEFT JOIN airlines ea ON ea.airline_id = e.airline_id
             LEFT JOIN countries ec ON ec.country_code = ea.country_code
            """;

    private final RowMapper<FlightCrew> mapper = (wynik, numer) -> {
        Employee pracownik = new Employee();
        pracownik.setEmployeeId(wynik.getInt("employee_id"));
        pracownik.setFirstName(wynik.getString("first_name"));
        pracownik.setLastName(wynik.getString("last_name"));
        pracownik.setPosition(wynik.getString("position"));
        pracownik.setPhoneNumber(wynik.getString("employee_phone"));
        pracownik.setEmail(wynik.getString("employee_email"));
        pracownik.setDateOfBirth(
                wynik.getObject("date_of_birth", LocalDate.class)
        );
        pracownik.setDateOfEmployment(
                wynik.getObject("date_of_employment", LocalDate.class)
        );

        Integer liniaId = wynik.getObject(
                "employee_airline_id", Integer.class
        );

        if (liniaId != null) {
            Airline linia = new Airline();
            linia.setAirlineId(liniaId);
            linia.setIataCode(wynik.getString("employee_airline_iata"));
            linia.setIcaoCode(wynik.getString("employee_airline_icao"));
            linia.setName(wynik.getString("employee_airline_name"));
            linia.setEmergencyPhoneNumber(
                    wynik.getString("employee_airline_phone")
            );
            linia.setCountry(
                    FlightRepository.odczytajKraj(wynik, "employee_country_")
            );
            pracownik.setAirline(linia);
        }

        FlightCrew przydzial = new FlightCrew();
        przydzial.setFlightCrewId(wynik.getInt("flight_crew_id"));
        przydzial.setFlight(FlightRepository.odczytajLot(wynik));
        przydzial.setEmployee(pracownik);
        przydzial.setRole(wynik.getString("role"));
        przydzial.setDutyStart(
                FlightRepository.odczytajCzas(wynik, "duty_start")
        );
        przydzial.setDutyEnd(
                FlightRepository.odczytajCzas(wynik, "duty_end")
        );
        przydzial.setStatus(wynik.getString("crew_status"));

        return przydzial;
    };

    public List<FlightCrew> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FlightCrew save(FlightCrew przydzial) {
        if (przydzial.getFlightCrewId() != null) {
            blad("Nie podawaj flightCrewId");
        }

        if (przydzial.getFlight() == null
                || przydzial.getFlight().getFlightId() == null
                || przydzial.getEmployee() == null
                || przydzial.getEmployee().getEmployeeId() == null) {
            blad("Podaj flight.flightId i employee.employeeId");
        }

        if (przydzial.getRole() == null
                || !List.of(
                "captain", "first_officer", "cabin_crew", "ground_staff"
        ).contains(przydzial.getRole())) {
            blad("Niepoprawna rola");
        }

        if (przydzial.getDutyStart() == null
                || przydzial.getDutyEnd() == null
                || !przydzial.getDutyEnd().isAfter(przydzial.getDutyStart())) {
            blad("Koniec dyzuru musi byc pozniej niz poczatek");
        }

        if (przydzial.getStatus() == null) {
            przydzial.setStatus("assigned");
        }

        if (!List.of(
                "assigned", "confirmed", "completed", "cancelled"
        ).contains(przydzial.getStatus())) {
            blad("Niepoprawny status przydzialu");
        }

        Integer lotId = przydzial.getFlight().getFlightId();
        Integer pracownikId = przydzial.getEmployee().getEmployeeId();

        List<Integer> loty = jdbcTemplate.query(
                "SELECT flight_id FROM flights WHERE flight_id = ? FOR UPDATE",
                (wynik, numer) -> wynik.getInt("flight_id"),
                lotId
        );

        if (loty.isEmpty()) {
            blad("Nie istnieje wskazany lot");
        }

        List<Integer> pracownicy = jdbcTemplate.query(
                """
                SELECT employee_id FROM employees
                WHERE employee_id = ? FOR UPDATE
                """,
                (wynik, numer) -> wynik.getInt("employee_id"),
                pracownikId
        );

        if (pracownicy.isEmpty()) {
            blad("Nie istnieje wskazany pracownik");
        }

        if (!"ground_staff".equals(przydzial.getRole())) {
            Integer zgodneLinie = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM employees e
                    JOIN flights f ON f.flight_id = ?
                    JOIN aircraft a ON a.aircraft_id = f.aircraft_id
                    WHERE e.employee_id = ?
                      AND e.airline_id = a.airline_id
                    """,
                    Integer.class,
                    lotId,
                    pracownikId
            );

            if (zgodneLinie == null || zgodneLinie == 0) {
                blad("Zaloga lotnicza musi nalezec do linii samolotu");
            }
        }

        if (!"cancelled".equals(przydzial.getStatus())) {
            Integer kolizje = jdbcTemplate.queryForObject(
                    """
                    SELECT COUNT(*) FROM flight_crew
                    WHERE employee_id = ?
                      AND status <> 'cancelled'
                      AND duty_start < ?
                      AND duty_end > ?
                    """,
                    Integer.class,
                    pracownikId,
                    LocalDateTime.ofInstant(
                            przydzial.getDutyEnd(), ZoneOffset.UTC
                    ),
                    LocalDateTime.ofInstant(
                            przydzial.getDutyStart(), ZoneOffset.UTC
                    )
            );

            if (kolizje != null && kolizje > 0) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Pracownik ma juz nakladajacy sie dyzur"
                );
            }
        }

        String sql = """
                INSERT INTO flight_crew
                    (flight_id, employee_id, role, duty_start, duty_end, status)
                VALUES (?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                zapytanie.setInt(1, lotId);
                zapytanie.setInt(2, pracownikId);
                zapytanie.setString(3, przydzial.getRole());
                FlightRepository.ustawCzas(
                        zapytanie, 4, przydzial.getDutyStart()
                );
                FlightRepository.ustawCzas(
                        zapytanie, 5, przydzial.getDutyEnd()
                );
                zapytanie.setString(6, przydzial.getStatus());

                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Pracownik jest juz przypisany do tego lotu",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID przydzialu");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE fc.flight_crew_id = ?",
                mapper,
                id.intValue()
        );
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, opis);
    }
}