package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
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

    public Certificate save(Certificate request) {
        return repository.save(request);
    }
}
