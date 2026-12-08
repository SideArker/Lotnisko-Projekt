package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateLoyaltyProgramRequest;
import pl.lotnisko.backend.dto.LoyaltyProgramResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.dto.AddLoyaltyPointsRequest;
import pl.lotnisko.backend.service.LoyaltyProgramService;

@RestController
@RequestMapping("/api/loyalty-program")
public class LoyaltyProgramController {
    private final LoyaltyProgramService service;

    public LoyaltyProgramController(LoyaltyProgramService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<LoyaltyProgramResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoyaltyProgramResponse create(@Valid @RequestBody CreateLoyaltyProgramRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public LoyaltyProgramResponse getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PatchMapping("/{id}/points")
    public LoyaltyProgramResponse addPoints(@PathVariable Integer id, @Valid @RequestBody AddLoyaltyPointsRequest request) {
        return service.addPoints(id, request);
    }
}
