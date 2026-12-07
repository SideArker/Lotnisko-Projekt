package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateAirlineRequest;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.model.Country;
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

    public Airline create(CreateAirlineRequest request) {
        if (!repository.referenceExists(request.countryCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified country does not exist");
        }
        Airline airline = new Airline();
        airline.setIataCode(request.iataCode());
        airline.setIcaoCode(request.icaoCode());
        airline.setName(request.name());
        airline.setEmergencyPhoneNumber(request.emergencyPhoneNumber());
        Country country = new Country();
        country.setCountryCode(request.countryCode());
        airline.setCountry(country);
        return repository.save(airline);
    }
}
