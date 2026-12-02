package pl.lotnisko.backend.repository;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.model.Certificate;

import java.sql.Statement;
import java.util.List;

@Repository
public class CertificateRepository {

    private final JdbcTemplate jdbcTemplate;

    public CertificateRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<Certificate> findAll() {
        String sql = """
                SELECT certificate_id, name
                FROM certificates
                """;

        return jdbcTemplate.query(sql, (resultSet, rowNumber) -> {
            Certificate certificate = new Certificate();
            certificate.setCertificateId(resultSet.getInt("certificate_id"));
            certificate.setName(resultSet.getString("name"));
            return certificate;
        });
    }

    public Certificate save(Certificate certificate) {
        if (certificate.getCertificateId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Do not provide certificateId"
            );
        }

        if (certificate.getName() == null
                || certificate.getName().isBlank()
                || certificate.getName().length() > 250) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Provide a certificate name of up to 250 characters"
            );
        }

        String sql = "INSERT INTO certificates (name) VALUES (?)";
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(connection -> {
                var statement = connection.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );
                statement.setString(1, certificate.getName());
                return statement;
            }, keyHolder);
        } catch (DuplicateKeyException exception) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "A certificate with this name already exists",
                    exception
            );
        }

        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated certificate ID");
        }

        certificate.setCertificateId(id.intValue());
        return certificate;
    }
}