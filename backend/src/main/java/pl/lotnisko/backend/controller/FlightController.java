package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateFlightRequest;
import pl.lotnisko.backend.dto.FlightResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.dto.UpdateFlightGateRequest;
import pl.lotnisko.backend.dto.UpdateFlightStatusRequest;
import pl.lotnisko.backend.service.FlightService;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/flights")
public class FlightController {
    private final FlightService flightService;

    public FlightController(FlightService flightService) {
        this.flightService = flightService;
    }

    @GetMapping
    public PageResponse<FlightResponse> flightSearch(
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return flightService.flightSearch(from, to, date, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public FlightResponse addFlight(@Valid @RequestBody CreateFlightRequest request) {
        return flightService.createFlight(request);
    }

    @GetMapping("/{id}")
    public FlightResponse getFlightById(@PathVariable Integer id) {
        return flightService.getFlightById(id);
    }

    @PatchMapping("/{id}/status")
    public FlightResponse updateStatus(@PathVariable Integer id, @Valid @RequestBody UpdateFlightStatusRequest request) {
        return flightService.updateStatus(id, request);
    }

    @PatchMapping("/{id}/gate")
    public FlightResponse updateGate(@PathVariable Integer id, @Valid @RequestBody UpdateFlightGateRequest request) {
        return flightService.updateGate(id, request);
    }
}
