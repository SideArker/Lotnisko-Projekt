package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.dto.CreateCertificateRequest;
import pl.lotnisko.backend.model.Certificate;
import pl.lotnisko.backend.repository.CertificateRepository;

import java.util.List;

@Service
public class CertificateService {
    private final CertificateRepository repository;

    public CertificateService(CertificateRepository repository) {
        this.repository = repository;
    }

    public List<Certificate> findAll() {
        return repository.findAll();
    }

    public Certificate create(CreateCertificateRequest request) {
        Certificate certificate = new Certificate();
        certificate.setName(request.name());
        try {
            return repository.save(certificate);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("A certificate with this name already exists", exception);
        }
    }
}
