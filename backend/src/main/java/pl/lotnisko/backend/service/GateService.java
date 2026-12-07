package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.repository.GateRepository;

import java.util.List;

@Service
public class GateService {
    private final GateRepository repository;

    public GateService(GateRepository repository) {
        this.repository = repository;
    }

    public List<Gate> findAll() {
        return repository.findAll();
    }

    public Gate save(Gate request) {
        return repository.save(request);
    }
}
