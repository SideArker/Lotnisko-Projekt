package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateLoungeAccessRequest;
import pl.lotnisko.backend.dto.LoungeAccessResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.service.LoungeAccessService;

@RestController
@RequestMapping("/api/lounge-access")
public class LoungeAccessController {
    private final LoungeAccessService service;

    public LoungeAccessController(LoungeAccessService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<LoungeAccessResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoungeAccessResponse create(@Valid @RequestBody CreateLoungeAccessRequest request) {
        return service.create(request);
    }
}
