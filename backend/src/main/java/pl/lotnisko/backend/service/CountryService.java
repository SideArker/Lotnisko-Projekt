package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import pl.lotnisko.backend.dto.CreateCountryRequest;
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

    public Country create(CreateCountryRequest request) {
        Country country = new Country();
        country.setCountryCode(request.countryCode());
        country.setName(request.name());
        country.setPhonePrefix(request.phonePrefix());
        return repository.save(country);
    }
}
