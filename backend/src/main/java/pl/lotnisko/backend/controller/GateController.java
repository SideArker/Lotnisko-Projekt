package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateGateRequest;
import pl.lotnisko.backend.dto.UpdateGateRequest;
import pl.lotnisko.backend.dto.UpdateStatusRequest;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.service.GateService;

import java.util.List;

@RestController
@RequestMapping("/api/gates")
public class GateController {
    private final GateService service;

    public GateController(GateService service) {
        this.service = service;
    }

    @GetMapping
    public List<Gate> findAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Gate create(@Valid @RequestBody CreateGateRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public Gate getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Gate update(@PathVariable Integer id, @Valid @RequestBody UpdateGateRequest request) {
        return service.update(id, request);
    }

    @PatchMapping("/{id}/status")
    public Gate updateStatus(@PathVariable Integer id, @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(id, request);
    }
}
