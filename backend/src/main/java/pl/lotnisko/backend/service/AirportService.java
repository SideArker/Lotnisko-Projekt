package pl.lotnisko.backend.service;


import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.AirportResponse;
import pl.lotnisko.backend.dto.CreateAirportRequest;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.model.Airport;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.repository.AirportRepository;
import pl.lotnisko.backend.repository.CountryRepository;

import java.util.ArrayList;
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


    private AirportResponse toResponse(Airport airport) {
        AirportResponse airportResponse = new AirportResponse();
        Country country = airport.getCountry();


        if (country != null) {
            airportResponse.setCountryCode(country.getCountryCode());
        }


        airportResponse.setAirportId(airport.getAirportId());
        airportResponse.setCity(airport.getCity());
        airportResponse.setIataCode(airport.getIataCode());
        airportResponse.setIcaoCode(airport.getIcaoCode());
        airportResponse.setName(airport.getName());

        return airportResponse;

    }


    public List<AirportResponse> getAllAirports() {
        List<AirportResponse> airportResponseList = new ArrayList<>();
        for (Airport airport : airportRepository.findAll()) {
            airportResponseList.add(toResponse(airport));
        }

        return airportResponseList;
    }

    public Airport createAirport(CreateAirportRequest request) {
        Airport airport = new Airport();
        Country country = countryRepository.findById(request.getCountryCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified country does not exist"));

        airport.setName(request.getName());
        airport.setCity(request.getCity());
        airport.setCountry(country);
        airport.setIataCode(request.getIataCode());
        airport.setIcaoCode(request.getIcaoCode());

        return airportRepository.save(airport);


    }

}
