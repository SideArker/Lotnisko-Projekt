package pl.lotnisko.backend.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.AirportResponse;
import pl.lotnisko.backend.dto.CreateAirportRequest;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.model.Airport;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.repository.AirportRepository;
import pl.lotnisko.backend.repository.CountryRepository;

import java.util.List;

@Service
public class AirportService {
    private final AirportRepository airportRepository;
    private final CountryRepository countryRepository;

    public AirportService(AirportRepository airportRepository, CountryRepository countryRepository) {
        this.airportRepository = airportRepository;
        this.countryRepository = countryRepository;
    }

    public AirportResponse getAirportById(Integer id) {
        Airport airport = airportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Airport not found: " + id));
        return toResponse(airport);
    }

    public List<AirportResponse> getAllAirports() {
        return airportRepository.findAll().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AirportResponse createAirport(CreateAirportRequest request) {
        Country country = countryRepository.findById(request.getCountryCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified country does not exist"));
        Airport airport = new Airport();
        airport.setName(request.getName());
        airport.setCity(request.getCity());
        airport.setCountry(country);
        airport.setIataCode(request.getIataCode());
        airport.setIcaoCode(request.getIcaoCode());
        try {
            return toResponse(airportRepository.save(airport));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Airport with IATA code " + airport.getIataCode()
                    + " or ICAO code " + airport.getIcaoCode() + " already exists", exception);
        }
    }

    @Transactional
    public AirportResponse updateAirport(Integer id, CreateAirportRequest request) {
        airportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Airport not found: " + id));
        Country country = countryRepository.findById(request.getCountryCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified country does not exist"));
        Airport airport = new Airport();
        airport.setAirportId(id);
        airport.setName(request.getName());
        airport.setCity(request.getCity());
        airport.setCountry(country);
        airport.setIataCode(request.getIataCode());
        airport.setIcaoCode(request.getIcaoCode());
        try {
            airportRepository.update(airport);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("Airport with IATA code " + airport.getIataCode()
                    + " or ICAO code " + airport.getIcaoCode() + " already exists", exception);
        }
        return getAirportById(id);
    }

    private AirportResponse toResponse(Airport airport) {
        AirportResponse response = new AirportResponse();
        response.setAirportId(airport.getAirportId());
        response.setCity(airport.getCity());
        response.setIataCode(airport.getIataCode());
        response.setIcaoCode(airport.getIcaoCode());
        response.setName(airport.getName());
        if (airport.getCountry() != null) {
            response.setCountryCode(airport.getCountry().getCountryCode());
        }
        return response;
    }
}
