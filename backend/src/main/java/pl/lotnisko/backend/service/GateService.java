package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateGateRequest;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.repository.GateRepository;

import java.util.List;

@Service
public class GateService {
    private final GateRepository repository;

    public GateService(GateRepository repository) {
        this.repository = repository;
    }

    public List<Gate> findAll() {
        return repository.findAll();
    }

    public Gate create(CreateGateRequest request) {
        if (!repository.referenceExists(request.terminalId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified terminal does not exist");
        }
        Gate gate = new Gate();
        Terminal terminal = new Terminal();
        terminal.setTerminalId(request.terminalId());
        gate.setTerminal(terminal);
        gate.setName(request.name());
        gate.setStatus(request.status() == null ? "open" : request.status());
        return repository.save(gate);
    }
}
