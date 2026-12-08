package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.AirportResponse;
import pl.lotnisko.backend.dto.CreateAirportRequest;
import pl.lotnisko.backend.service.AirportService;

import java.util.List;

@RestController
@RequestMapping("/api/airports")
public class AirportController {
    private final AirportService airportService;

    public AirportController(AirportService airportService) {
        this.airportService = airportService;
    }

    @GetMapping
    public List<AirportResponse> getAllAirports() {
        return airportService.getAllAirports();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AirportResponse addAirport(@Valid @RequestBody CreateAirportRequest request) {
        return airportService.createAirport(request);
    }

    @GetMapping("/{id}")
    public AirportResponse getAirportById(@PathVariable Integer id) {
        return airportService.getAirportById(id);
    }

    @PutMapping("/{id}")
    public AirportResponse updateAirport(@PathVariable Integer id, @Valid @RequestBody CreateAirportRequest request) {
        return airportService.updateAirport(id, request);
    }
}
