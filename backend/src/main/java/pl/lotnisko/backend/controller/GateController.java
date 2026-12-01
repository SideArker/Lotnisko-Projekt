package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.repository.GateSqlRepository;

import java.util.List;

@RestController
@RequestMapping("/api/gates")
public class GateController {

    private final GateSqlRepository gateSqlRepository;

    public GateController(GateSqlRepository gateSqlRepository) {
        this.gateSqlRepository = gateSqlRepository;
    }

    @GetMapping
    public List<Gate> getAllGates() {
        return gateSqlRepository.findAll();
    }

    @PostMapping
    public Gate addGate(@RequestBody Gate request) {
        return gateSqlRepository.save(request);
    }
}