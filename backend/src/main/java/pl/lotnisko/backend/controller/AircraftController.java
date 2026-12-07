package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateAircraftRequest;
import pl.lotnisko.backend.model.Aircraft;
import pl.lotnisko.backend.service.AircraftService;

import java.util.List;

@RestController
@RequestMapping("/api/aircraft")
public class AircraftController {
    private final AircraftService service;

    public AircraftController(AircraftService service) {
        this.service = service;
    }

    @GetMapping
    public List<Aircraft> findAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Aircraft create(@Valid @RequestBody CreateAircraftRequest request) {
        return service.create(request);
    }
}
