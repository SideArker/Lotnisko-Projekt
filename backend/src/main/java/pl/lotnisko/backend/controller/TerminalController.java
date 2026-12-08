package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateTerminalRequest;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.service.TerminalService;

import java.util.List;

@RestController
@RequestMapping("/api/terminals")
public class TerminalController {
    private final TerminalService service;

    public TerminalController(TerminalService service) {
        this.service = service;
    }

    @GetMapping
    public List<Terminal> findAll() {
        return service.findAll();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Terminal create(@Valid @RequestBody CreateTerminalRequest request) {
        return service.create(request);
    }

    @GetMapping("/{id}")
    public Terminal getById(@PathVariable Integer id) {
        return service.getById(id);
    }

    @PutMapping("/{id}")
    public Terminal update(@PathVariable Integer id, @Valid @RequestBody CreateTerminalRequest request) {
        return service.update(id, request);
    }
}
