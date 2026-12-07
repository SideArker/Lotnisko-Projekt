package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import pl.lotnisko.backend.model.Aircraft;
import pl.lotnisko.backend.repository.AircraftRepository;

import java.util.List;

@Service
public class AircraftService {
    private final AircraftRepository repository;

    public AircraftService(AircraftRepository repository) {
        this.repository = repository;
    }

    public List<Aircraft> findAll() {
        return repository.findAll();
    }

    public Aircraft save(Aircraft request) {
        return repository.save(request);
    }
}
