package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.repository.AirlineRepository;

import java.util.List;

@Service
public class AirlineService {
    private final AirlineRepository repository;

    public AirlineService(AirlineRepository repository) {
        this.repository = repository;
    }

    public List<Airline> findAll() {
        return repository.findAll();
    }

    public Airline save(Airline request) {
        return repository.save(request);
    }
}
