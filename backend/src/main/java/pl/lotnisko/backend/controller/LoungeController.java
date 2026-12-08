package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateLoungeRequest;
import pl.lotnisko.backend.model.Lounge;
import pl.lotnisko.backend.service.LoungeService;

import java.util.List;

@RestController
@RequestMapping("/api/lounges")
public class LoungeController {
    private final LoungeService service;

    public LoungeController(LoungeService service) {
        this.service = service;
    }

    @GetMapping
    public List<Lounge> findAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Lounge create(@Valid @RequestBody CreateLoungeRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public Lounge getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Lounge update(@PathVariable Integer id, @Valid @RequestBody CreateLoungeRequest request) {
        return service.update(id, request);
    }
}
