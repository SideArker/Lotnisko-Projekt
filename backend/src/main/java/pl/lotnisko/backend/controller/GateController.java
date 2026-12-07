package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.service.GateService;

import java.util.List;

@RestController
@RequestMapping("/api/gates")
public class GateController {

    private final GateService gateService;

    public GateController(GateService gateService) {
        this.gateService = gateService;
    }

    @GetMapping
    public List<Gate> getAllGates() {
        return gateService.findAll();
    }

    @PostMapping
    public Gate addGate(@RequestBody Gate request) {
        return gateService.save(request);
    }
}