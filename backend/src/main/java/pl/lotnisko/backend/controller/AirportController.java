package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Airport;
import pl.lotnisko.backend.repository.AirportSqlRepository;
import java.util.List;

@RestController
@RequestMapping("/api/airports")
public class AirportController {

    private final AirportSqlRepository airportSqlRepository;

    public AirportController(AirportSqlRepository airportSqlRepository) {
        this.airportSqlRepository = airportSqlRepository;
    }

    @GetMapping
    public List<Airport> getAllAirports() {
        return airportSqlRepository.findAll();
    }

    @PostMapping
    public Airport addAirport(@RequestBody Airport request) {
        return airportSqlRepository.save(request);
    }
}