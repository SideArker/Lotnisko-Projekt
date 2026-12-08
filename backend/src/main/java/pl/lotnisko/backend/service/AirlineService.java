package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.dto.CreateAirlineRequest;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.repository.AirlineRepository;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;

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

    @Transactional(readOnly = true)
    public Airline getById(Integer id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    @Transactional
    public Airline update(Integer id, CreateAirlineRequest request) {
        getById(id);
        if (!repository.referenceExists(request.countryCode())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified country does not exist");
        }
        Airline airline = new Airline();
        airline.setAirlineId(id);
        airline.setIataCode(request.iataCode());
        airline.setIcaoCode(request.icaoCode());
        airline.setName(request.name());
        airline.setEmergencyPhoneNumber(request.emergencyPhoneNumber());
        Country country = new Country();
        country.setCountryCode(request.countryCode());
        airline.setCountry(country);
        try {
            repository.update(airline);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("An airline with IATA code " + request.iataCode()
                    + " or ICAO code " + request.icaoCode() + " already exists", exception);
        }
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Airline not found: " + id);
    }
}
