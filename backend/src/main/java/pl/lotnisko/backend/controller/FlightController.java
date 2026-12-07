package pl.lotnisko.backend.controller;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Flight;
import pl.lotnisko.backend.repository.FlightRepository;
import pl.lotnisko.backend.service.FlightService;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/flights")
public class FlightController {

    private final FlightRepository flightRepository;
    private final FlightService flightService;

    public FlightController(
            FlightRepository flightRepository,
            FlightService flightService
    ) {
        this.flightRepository = flightRepository;
        this.flightService = flightService;
    }

    @GetMapping
    public List<Flight> flightSearch(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {



        return flightService.flightSearch(from, to, date, page, size);
    }

    @PostMapping
    public Flight addFlight(@RequestBody Flight request) {
        return flightRepository.save(request);
    }
}