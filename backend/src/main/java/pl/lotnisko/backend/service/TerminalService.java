package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import pl.lotnisko.backend.model.Terminal;
import pl.lotnisko.backend.repository.TerminalRepository;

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

    public Terminal save(Terminal request) {
        return repository.save(request);
    }
}
