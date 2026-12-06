package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Lounge;
import pl.lotnisko.backend.repository.LoungeRepository;

import java.util.List;

@RestController
@RequestMapping("/api/lounges")
public class LoungeController {

    private final LoungeRepository loungeRepository;

    public LoungeController(LoungeRepository loungeRepository) {
        this.loungeRepository = loungeRepository;
    }

    @GetMapping
    public List<Lounge> getAllLounges() {
        return loungeRepository.findAll();
    }

    @PostMapping
    public Lounge addLounge(@RequestBody Lounge request) {
        return loungeRepository.save(request);
    }
}