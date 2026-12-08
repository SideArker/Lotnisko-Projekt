package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateFlightCrewRequest;
import pl.lotnisko.backend.dto.FlightCrewResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.dto.UpdateStatusRequest;
import pl.lotnisko.backend.service.FlightCrewService;

@RestController
@RequestMapping("/api/flight-crew")
public class FlightCrewController {
    private final FlightCrewService service;

    public FlightCrewController(FlightCrewService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<FlightCrewResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlightCrewResponse create(@Valid @RequestBody CreateFlightCrewRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public FlightCrewResponse getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PatchMapping("/{id}/status")
    public FlightCrewResponse updateStatus(@PathVariable Integer id, @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(id, request);
    }
}
