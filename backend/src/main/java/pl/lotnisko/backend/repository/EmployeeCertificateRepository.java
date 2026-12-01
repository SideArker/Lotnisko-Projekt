package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Certificate;
import pl.lotnisko.backend.model.EmployeeCertificate;

import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;

@Repository
public class EmployeeCertificateRepository {

    private final JdbcTemplate jdbcTemplate;

    public EmployeeCertificateRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private static final String SELECT =
            "SELECT " + EmployeeRepository.KOLUMNY + """
            , ec.employee_certificate_id, ec.issue_date, ec.expiry_date,
              ce.certificate_id, ce.name AS certificate_name
            """ + EmployeeRepository.TABELE + """
             JOIN employee_certificates ec ON ec.employee_id = e.employee_id
             JOIN certificates ce ON ce.certificate_id = ec.certificate_id
            """;

    private final RowMapper<EmployeeCertificate> mapper = (wynik, numer) -> {
        Certificate certyfikat = new Certificate();
        certyfikat.setCertificateId(wynik.getInt("certificate_id"));
        certyfikat.setName(wynik.getString("certificate_name"));

        EmployeeCertificate wydanie = new EmployeeCertificate();
        wydanie.setEmployeeCertificateId(
                wynik.getInt("employee_certificate_id")
        );
        wydanie.setEmployee(
                EmployeeRepository.MAPPER.mapRow(wynik, numer)
        );
        wydanie.setCertificate(certyfikat);
        wydanie.setIssueDate(
                wynik.getObject("issue_date", LocalDate.class)
        );
        wydanie.setExpiryDate(
                wynik.getObject("expiry_date", LocalDate.class)
        );

        return wydanie;
    };

    public List<EmployeeCertificate> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    @Transactional
    public EmployeeCertificate save(EmployeeCertificate wydanie) {
        if (wydanie.getEmployeeCertificateId() != null) {
            blad("Nie podawaj employeeCertificateId");
        }

        if (wydanie.getEmployee() == null
                || wydanie.getEmployee().getEmployeeId() == null
                || wydanie.getCertificate() == null
                || wydanie.getCertificate().getCertificateId() == null) {
            blad("Podaj employee.employeeId i certificate.certificateId");
        }

        if (wydanie.getIssueDate() == null) {
            blad("Podaj issueDate");
        }

        if (wydanie.getExpiryDate() != null
                && wydanie.getExpiryDate().isBefore(wydanie.getIssueDate())) {
            blad("Wygasniecie nie moze byc przed wydaniem");
        }

        Integer pracownikId = wydanie.getEmployee().getEmployeeId();
        Integer certyfikatId = wydanie.getCertificate().getCertificateId();

        Integer pracownicy = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM employees WHERE employee_id = ?",
                Integer.class,
                pracownikId
        );

        if (pracownicy == null || pracownicy == 0) {
            blad("Nie istnieje wskazany pracownik");
        }

        Integer certyfikaty = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM certificates WHERE certificate_id = ?",
                Integer.class,
                certyfikatId
        );

        if (certyfikaty == null || certyfikaty == 0) {
            blad("Nie istnieje wskazany certyfikat");
        }

        String sql = """
                INSERT INTO employee_certificates
                    (employee_id, certificate_id, issue_date, expiry_date)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                zapytanie.setInt(1, pracownikId);
                zapytanie.setInt(2, certyfikatId);
                zapytanie.setObject(3, wydanie.getIssueDate());
                zapytanie.setObject(
                        4, wydanie.getExpiryDate(), java.sql.Types.DATE
                );

                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "To wydanie certyfikatu jest juz zapisane",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwrocila ID wydania");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE ec.employee_certificate_id = ?",
                mapper,
                id.intValue()
        );
    }

    private static void blad(String opis) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, opis);
    }
}