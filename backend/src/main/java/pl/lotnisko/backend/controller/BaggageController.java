package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateBaggageRequest;
import pl.lotnisko.backend.dto.BaggageResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.dto.UpdateStatusRequest;
import pl.lotnisko.backend.service.BaggageService;

@RestController
@RequestMapping("/api/baggage")
public class BaggageController {
    private final BaggageService service;

    public BaggageController(BaggageService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<BaggageResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BaggageResponse create(@Valid @RequestBody CreateBaggageRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public BaggageResponse getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PatchMapping("/{id}/status")
    public BaggageResponse updateStatus(@PathVariable Integer id, @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(id, request);
    }
}
