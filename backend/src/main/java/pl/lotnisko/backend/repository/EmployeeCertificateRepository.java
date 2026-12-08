package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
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

    public EmployeeCertificate save(EmployeeCertificate assignment) {
        Integer employeeId = assignment.getEmployee().getEmployeeId();
        Integer certificateId = assignment.getCertificate().getCertificateId();

        String sql = """
                INSERT INTO employee_certificates
                    (employee_id, certificate_id, issue_date, expiry_date)
                VALUES (?, ?, ?, ?)
                """;

        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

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

    public List<EmployeeCertificate> findPage(int page, int size) {
        return jdbcTemplate.query(SELECT + " ORDER BY ec.employee_certificate_id LIMIT ? OFFSET ?", mapper, size, (long) page * size);
    }

    public long countAll() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM employee_certificates", Long.class);
        return count == null ? 0 : count;
    }

    public boolean employeeExists(Integer id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM employees WHERE employee_id = ?", Integer.class, id);
        return count != null && count > 0;
    }

    public boolean certificateExists(Integer id) {
        Integer count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM certificates WHERE certificate_id = ?", Integer.class, id);
        return count != null && count > 0;
    }

}
