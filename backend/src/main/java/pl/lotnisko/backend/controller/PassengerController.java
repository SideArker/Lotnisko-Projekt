package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreatePassengerRequest;
import pl.lotnisko.backend.dto.PassengerResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.service.PassengerService;

@RestController
@RequestMapping("/api/passengers")
public class PassengerController {
    private final PassengerService service;

    public PassengerController(PassengerService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<PassengerResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PassengerResponse createPassenger(@Valid @RequestBody CreatePassengerRequest request) {
        return service.createPassenger(request);
    }

    @GetMapping("/{id}")
    public PassengerResponse getPassengerById(@PathVariable Integer id) {
        return service.getPassengerById(id);
    }

    @PutMapping("/{id}")
    public PassengerResponse updatePassenger(@PathVariable Integer id, @Valid @RequestBody CreatePassengerRequest request) {
        return service.updatePassenger(id, request);
    }
}
