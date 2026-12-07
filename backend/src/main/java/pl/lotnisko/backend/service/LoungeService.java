package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import pl.lotnisko.backend.model.Lounge;
import pl.lotnisko.backend.repository.LoungeRepository;

import java.util.List;

@Service
public class LoungeService {
    private final LoungeRepository repository;

    public LoungeService(LoungeRepository repository) {
        this.repository = repository;
    }

    public List<Lounge> findAll() {
        return repository.findAll();
    }

    public Lounge save(Lounge request) {
        return repository.save(request);
    }
}
