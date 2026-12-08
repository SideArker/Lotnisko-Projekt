package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.transaction.annotation.Transactional;
import pl.lotnisko.backend.dto.CreateGateRequest;
import pl.lotnisko.backend.dto.UpdateGateRequest;
import pl.lotnisko.backend.dto.UpdateStatusRequest;
import pl.lotnisko.backend.model.Gate;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.repository.GateRepository;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class GateService {
    private static final StatusTransitions STATUS_TRANSITIONS = new StatusTransitions("gate", Map.of(
            "open", Set.of("closed", "maintenance"),
            "closed", Set.of("open", "maintenance"),
            "maintenance", Set.of("open", "closed")
    ));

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

    @Transactional(readOnly = true)
    public Gate getById(Integer id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    @Transactional
    public Gate update(Integer id, UpdateGateRequest request) {
        if (!repository.lockById(id)) {
            throw notFound(id);
        }
        if (!repository.referenceExists(request.terminalId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified terminal does not exist");
        }
        repository.update(id, request.terminalId(), request.name());
        return getById(id);
    }

    @Transactional
    public Gate updateStatus(Integer id, UpdateStatusRequest request) {
        if (!repository.lockById(id)) {
            throw notFound(id);
        }
        Gate gate = getById(id);
        STATUS_TRANSITIONS.check(gate.getStatus(), request.status());
        if (!"open".equals(request.status()) && repository.countBoardingFlights(id) > 0) {
            throw new ConflictException("The gate cannot be closed while a flight is boarding at it");
        }
        repository.updateStatus(id, request.status());
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Gate not found: " + id);
    }
}
