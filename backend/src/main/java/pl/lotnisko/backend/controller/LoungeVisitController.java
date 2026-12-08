package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateLoungeVisitRequest;
import pl.lotnisko.backend.dto.LoungeVisitResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.service.LoungeVisitService;

import java.time.Instant;

@RestController
@RequestMapping("/api/lounge-visits")
public class LoungeVisitController {
    private final LoungeVisitService service;

    public LoungeVisitController(LoungeVisitService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<LoungeVisitResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public LoungeVisitResponse create(@Valid @RequestBody CreateLoungeVisitRequest request) {
        return service.create(request);
    }

    @PatchMapping("/{visitId}/exit")
    public LoungeVisitResponse closeVisit(@PathVariable("visitId") Integer visitId,
                                          @RequestParam("exitTime") Instant exitTime) {
        return service.closeVisit(visitId, exitTime);
    }
}
