package pl.lotnisko.backend.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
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
        String sql = "INSERT INTO certificates (name) VALUES (?)";
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();

        jdbcTemplate.update(connection -> {
            var statement = connection.prepareStatement(
                    sql, Statement.RETURN_GENERATED_KEYS
            );
            statement.setString(1, certificate.getName());
            return statement;
        }, keyHolder);


        Number id = keyHolder.getKey();

        if (id == null) {
            throw new IllegalStateException("The database did not return the generated certificate ID");
        }

        certificate.setCertificateId(id.intValue());
        return certificate;
    }
}