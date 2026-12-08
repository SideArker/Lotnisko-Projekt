package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateAircraftRequest;
import pl.lotnisko.backend.dto.AircraftResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.service.AircraftService;

@RestController
@RequestMapping("/api/aircraft")
public class AircraftController {
    private final AircraftService service;

    public AircraftController(AircraftService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<AircraftResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AircraftResponse create(@Valid @RequestBody CreateAircraftRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public AircraftResponse getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public AircraftResponse update(@PathVariable Integer id, @Valid @RequestBody CreateAircraftRequest request) {
        return service.update(id, request);
    }
}
