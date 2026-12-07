package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.service.TerminalService;

import java.util.List;

@RestController
@RequestMapping("/api/terminals")
public class TerminalController {

    private final TerminalService terminalService;

    public TerminalController(TerminalService terminalService) {
        this.terminalService = terminalService;
    }

    @GetMapping
    public List<Terminal> getAllTerminals() {
        return terminalService.findAll();
    }

    @PostMapping
    public Terminal addTerminal(@RequestBody Terminal request) {
        return terminalService.save(request);
    }
}