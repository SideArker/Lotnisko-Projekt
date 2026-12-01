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

        return jdbcTemplate.query(sql, (wynik, numerWiersza) -> {
            Certificate certyfikat = new Certificate();
            certyfikat.setCertificateId(wynik.getInt("certificate_id"));
            certyfikat.setName(wynik.getString("name"));
            return certyfikat;
        });
    }

    public Certificate save(Certificate certyfikat) {
        if (certyfikat.getCertificateId() != null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Nie podawaj certificateId"
            );
        }

        if (certyfikat.getName() == null
                || certyfikat.getName().isBlank()
                || certyfikat.getName().length() > 250) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Podaj nazwę certyfikatu o długości do 250 znaków"
            );
        }

        String sql = "INSERT INTO certificates (name) VALUES (?)";
        GeneratedKeyHolder klucz = new GeneratedKeyHolder();

        try {
            jdbcTemplate.update(polaczenie -> {
                var zapytanie = polaczenie.prepareStatement(
                        sql, Statement.RETURN_GENERATED_KEYS
                );
                zapytanie.setString(1, certyfikat.getName());
                return zapytanie;
            }, klucz);
        } catch (DuplicateKeyException blad) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Certyfikat o tej nazwie już istnieje",
                    blad
            );
        }

        Number id = klucz.getKey();

        if (id == null) {
            throw new IllegalStateException("Baza nie zwróciła ID certyfikatu");
        }

        certyfikat.setCertificateId(id.intValue());
        return certyfikat;
    }
}