package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.repository.TerminalSqlRepository;

import java.util.List;

@RestController
@RequestMapping("/api/terminals")
public class TerminalController {

    private final TerminalSqlRepository terminalSqlRepository;

    public TerminalController(TerminalSqlRepository terminalSqlRepository) {
        this.terminalSqlRepository = terminalSqlRepository;
    }

    @GetMapping
    public List<Terminal> getAllTerminals() {
        return terminalSqlRepository.findAll();
    }

    @PostMapping
    public Terminal addTerminal(@RequestBody Terminal request) {
        return terminalSqlRepository.save(request);
    }
}