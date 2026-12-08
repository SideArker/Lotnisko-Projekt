package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateAirlineRequest;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.service.AirlineService;

import java.util.List;

@RestController
@RequestMapping("/api/airlines")
public class AirlineController {
    private final AirlineService service;

    public AirlineController(AirlineService service) {
        this.service = service;
    }

    @GetMapping
    public List<Airline> findAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Airline create(@Valid @RequestBody CreateAirlineRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public Airline getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Airline update(@PathVariable Integer id, @Valid @RequestBody CreateAirlineRequest request) {
        return service.update(id, request);
    }
}
