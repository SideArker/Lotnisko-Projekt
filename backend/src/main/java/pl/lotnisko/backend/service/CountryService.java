package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.repository.CountryRepository;

import java.util.List;

@Service
public class CountryService {
    private final CountryRepository repository;

    public CountryService(CountryRepository repository) {
        this.repository = repository;
    }

    public List<Country> findAll() {
        return repository.findAll();
    }

    public Country save(Country request) {
        return repository.save(request);
    }
}
