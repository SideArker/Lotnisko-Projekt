package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Employee;

import java.sql.Statement;
import java.sql.Types;
import java.time.LocalDate;
import java.util.List;

@Repository
public class EmployeeRepository {

    private final JdbcTemplate jdbcTemplate;

    public EmployeeRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    static final String KOLUMNY = """
            e.employee_id, e.first_name, e.last_name,
            e.`position`, e.phone_number AS employee_phone,
            e.email AS employee_email,
            e.date_of_birth, e.date_of_employment,
            """ + AirlineRepository.KOLUMNY;

    static final String TABELE = """
             FROM employees e
             LEFT JOIN airlines a ON a.airline_id = e.airline_id
             LEFT JOIN countries c ON c.country_code = a.country_code
            """;

    static final RowMapper<Employee> MAPPER = (wynik, numer) -> {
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

        if (wynik.getObject("airline_id", Integer.class) != null) {
            pracownik.setAirline(
                    AirlineRepository.MAPPER.mapRow(wynik, numer)
            );
        }

        return pracownik;
    };

    private static final String SELECT = "SELECT " + KOLUMNY + TABELE;

    public List<Employee> findAll() {
        return jdbcTemplate.query(SELECT, MAPPER);
    }

    @Transactional
    public Employee save(Employee pracownik) {
        if (pracownik.getEmployeeId() != null) {
            blad("Nie podawaj employeeId");
        }

        sprawdzTekst(pracownik.getFirstName(), 100, "firstName");
        sprawdzTekst(pracownik.getLastName(), 100, "lastName");
        sprawdzTekst(pracownik.getPosition(), 100, "position");
        sprawdzTekst(pracownik.getPhoneNumber(), 20, "phoneNumber");
        sprawdzTekst(pracownik.getEmail(), 255, "email");

        if (pracownik.getDateOfBirth() == null
                || pracownik.getDateOfEmployment() == null
                || !pracownik.getDateOfEmployment()
                .isAfter(pracownik.getDateOfBirth())) {
            blad("Data zatrudnienia musi byc pozniejsza od daty urodzenia");
        }

        Integer liniaId = pracownik.getAirline() == null
                ? null : pracownik.getAirline().getAirlineId();

        if (pracownik.getAirline() != null && liniaId == null) {
            blad("Podaj airline.airlineId albo airline: null");
        }

        if (liniaId != null) {
            Integer liczba = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM airlines WHERE airline_id = ?",
                    Integer.class,
                    liniaId
            );

            if (liczba == null || liczba == 0) {
                blad("Nie istnieje wskazana linia lotnicza");
            }
        }

        String sql = """
                INSERT INTO employees (
                    airline_id, first_name, last_name, `position`,
                    phone_number, email, date_of_birth, date_of_employment
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                if (liniaId == null) {
                    zapytanie.setNull(1, Types.INTEGER);
                } else {
                    zapytanie.setInt(1, liniaId);
                }

                zapytanie.setString(2, pracownik.getFirstName());
                zapytanie.setString(3, pracownik.getLastName());
                zapytanie.setString(4, pracownik.getPosition());
                zapytanie.setString(5, pracownik.getPhoneNumber());
                zapytanie.setString(6, pracownik.getEmail());
                zapytanie.setObject(7, pracownik.getDateOfBirth());
                zapytanie.setObject(8, pracownik.getDateOfEmployment());

                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Ten email pracownika jest juz uzywany",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID pracownika");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE e.employee_id = ?",
                MAPPER,
                id.intValue()
        );
    }

    private static void sprawdzTekst(String tekst, int limit, String pole) {
        if (tekst == null || tekst.isBlank() || tekst.length() > limit) {
            blad("Podaj " + pole + ", maksymalnie " + limit + " znakow");
        }
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, opis);
    }
}