package pl.lotnisko.backend.service;


import org.springframework.stereotype.Service;
import pl.lotnisko.backend.dto.AirportResponse;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.model.Airport;
import pl.lotnisko.backend.model.Country;
import pl.lotnisko.backend.repository.AirportRepository;

import java.util.ArrayList;
import java.util.List;

@Service
public class AirportService {

    private final AirportRepository airportRepository;

    public AirportService(AirportRepository airportRepository) {
        this.airportRepository = airportRepository;
    }

    public AirportResponse getAirportById(Integer id) {
        Airport airport = airportRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Airport not found: " + id));

        return toResponse(airport);

    }


    private AirportResponse toResponse(Airport airport) {
        AirportResponse airportResponse = new AirportResponse();
        Country country = airport.getCountry();


        /* For now. Country validation later */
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

}
