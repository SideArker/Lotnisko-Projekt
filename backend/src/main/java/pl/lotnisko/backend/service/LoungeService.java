package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.dto.CreateLoungeRequest;
import pl.lotnisko.backend.model.Lounge;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.repository.LoungeRepository;

import java.util.List;

@Service
public class LoungeService {
    private final LoungeRepository repository;

    public LoungeService(LoungeRepository repository) {
        this.repository = repository;
    }

    public List<Lounge> findAll() {
        return repository.findAll();
    }

    public Lounge create(CreateLoungeRequest request) {
        if (!repository.referenceExists(request.terminalId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified terminal does not exist");
        }
        Lounge lounge = new Lounge();
        Terminal terminal = new Terminal();
        terminal.setTerminalId(request.terminalId());
        lounge.setTerminal(terminal);
        lounge.setName(request.name());
        lounge.setCapacity(request.capacity());
        try {
            return repository.save(lounge);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("A lounge with this name already exists in this terminal", exception);
        }
    }

    @Transactional(readOnly = true)
    public Lounge getById(Integer id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    @Transactional
    public Lounge update(Integer id, CreateLoungeRequest request) {
        if (!repository.lockById(id)) {
            throw notFound(id);
        }
        if (!repository.referenceExists(request.terminalId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified terminal does not exist");
        }
        if (request.capacity() != null && repository.countOpenVisits(id) > request.capacity()) {
            throw new ConflictException("The capacity cannot be lower than the number of guests currently in the lounge");
        }
        Lounge lounge = new Lounge();
        lounge.setLoungeId(id);
        Terminal terminal = new Terminal();
        terminal.setTerminalId(request.terminalId());
        lounge.setTerminal(terminal);
        lounge.setName(request.name());
        lounge.setCapacity(request.capacity());
        try {
            repository.update(lounge);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("A lounge with this name already exists in this terminal", exception);
        }
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Lounge not found: " + id);
    }
}
