package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.FlightCrew;
import pl.lotnisko.backend.repository.FlightCrewRepository;

import java.util.List;

@RestController
@RequestMapping("/api/flight-crew")
public class FlightCrewController {

    private final FlightCrewRepository flightCrewRepository;

    public FlightCrewController(FlightCrewRepository flightCrewRepository) {
        this.flightCrewRepository = flightCrewRepository;
    }

    @GetMapping
    public List<FlightCrew> getAllCrew() {
        return flightCrewRepository.findAll();
    }

    @PostMapping
    public FlightCrew addCrew(@RequestBody FlightCrew request) {
        return flightCrewRepository.save(request);
    }
}