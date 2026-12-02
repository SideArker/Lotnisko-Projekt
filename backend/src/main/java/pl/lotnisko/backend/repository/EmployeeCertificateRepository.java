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
            "SELECT " + EmployeeRepository.COLUMNS + """
            , ec.employee_certificate_id, ec.issue_date, ec.expiry_date,
              ce.certificate_id, ce.name AS certificate_name
            """ + EmployeeRepository.FROM_CLAUSE + """
             JOIN employee_certificates ec ON ec.employee_id = e.employee_id
             JOIN certificates ce ON ce.certificate_id = ec.certificate_id
            """;

    private final RowMapper<EmployeeCertificate> mapper = (resultSet, rowNumber) -> {
        Certificate certificate = new Certificate();
        certificate.setCertificateId(resultSet.getInt("certificate_id"));
        certificate.setName(resultSet.getString("certificate_name"));

        EmployeeCertificate assignment = new EmployeeCertificate();
        assignment.setEmployeeCertificateId(
                resultSet.getInt("employee_certificate_id")
        );
        assignment.setEmployee(
                EmployeeRepository.MAPPER.mapRow(resultSet, rowNumber)
        );
        assignment.setCertificate(certificate);
        assignment.setIssueDate(
                resultSet.getObject("issue_date", LocalDate.class)
        );
        assignment.setExpiryDate(
                resultSet.getObject("expiry_date", LocalDate.class)
        );

        return assignment;
    };

    public List<EmployeeCertificate> findAll() {
        return jdbcTemplate.query(SELECT, mapper);
    }

    @Transactional
    public EmployeeCertificate save(EmployeeCertificate assignment) {
        if (assignment.getEmployeeCertificateId() != null) {
            badRequest("Do not provide employeeCertificateId");
        }

        if (assignment.getEmployee() == null
                || assignment.getEmployee().getEmployeeId() == null
                || assignment.getCertificate() == null
                || assignment.getCertificate().getCertificateId() == null) {
            badRequest("Provide employee.employeeId and certificate.certificateId");
        }

        if (assignment.getIssueDate() == null) {
            badRequest("Provide issueDate");
        }

        if (assignment.getExpiryDate() != null
                && assignment.getExpiryDate().isBefore(assignment.getIssueDate())) {
            badRequest("Expiry must not be before the issue date");
        }

        Integer employeeId = assignment.getEmployee().getEmployeeId();
        Integer certificateId = assignment.getCertificate().getCertificateId();

        Integer employeeIds = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM employees WHERE employee_id = ?",
                Integer.class,
                employeeId
        );

        if (employeeIds == null || employeeIds == 0) {
            badRequest("The specified employee does not exist");
        }

        Integer certificateCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM certificates WHERE certificate_id = ?",
                Integer.class,
                certificateId
        );

        if (certificateCount == null || certificateCount == 0) {
            badRequest("The specified certificate does not exist");
        }

        String sql = """
                INSERT INTO employee_certificates
                    (employee_id, certificate_id, issue_date, expiry_date)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );

                statement.setInt(1, employeeId);
                statement.setInt(2, certificateId);
                statement.setObject(3, assignment.getIssueDate());
                statement.setObject(
                        4, assignment.getExpiryDate(), java.sql.Types.DATE
                );

                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "This certificate issuance is already recorded",
                    exception
            );
        }

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated certificate issuance ID");
        }

        return jdbcTemplate.queryForObject(
                SELECT + " WHERE ec.employee_certificate_id = ?",
                mapper,
                id.intValue()
        );
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}