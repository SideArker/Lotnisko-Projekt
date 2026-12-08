package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.lotnisko.backend.dto.CreateTerminalRequest;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.repository.TerminalRepository;
import pl.lotnisko.backend.exception.ResourceNotFoundException;

import java.util.List;

@Service
public class TerminalService {
    private final TerminalRepository repository;

    public TerminalService(TerminalRepository repository) {
        this.repository = repository;
    }

    public List<Terminal> findAll() {
        return repository.findAll();
    }

    public Terminal create(CreateTerminalRequest request) {
        Terminal terminal = new Terminal();
        terminal.setName(request.name());
        terminal.setTerminalType(request.terminalType());
        terminal.setStatus(request.status());
        return repository.save(terminal);
    }

    @Transactional(readOnly = true)
    public Terminal getById(Integer id) {
        return repository.findById(id).orElseThrow(() -> notFound(id));
    }

    @Transactional
    public Terminal update(Integer id, CreateTerminalRequest request) {
        getById(id);
        Terminal terminal = new Terminal();
        terminal.setTerminalId(id);
        terminal.setName(request.name());
        terminal.setTerminalType(request.terminalType());
        terminal.setStatus(request.status());
        repository.update(terminal);
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Terminal not found: " + id);
    }
}
