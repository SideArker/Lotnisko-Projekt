package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.repository.CountrySqlRepository;

import java.util.List;

@RestController
@RequestMapping("/api/countries")
public class CountryController {

    private final CountrySqlRepository countrySqlRepository;

    public CountryController(CountrySqlRepository countrySqlRepository) {
        this.countrySqlRepository = countrySqlRepository;
    }

    @GetMapping
    public List<Country> getAllCountries() {
        return countrySqlRepository.findAll();
    }

    @PostMapping
    public Country addCountry(@RequestBody Country request) {
        return countrySqlRepository.save(request);
    }
}