package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.LoungeAccess;
import pl.lotnisko.backend.repository.LoungeAccessRepository;

import java.util.List;

@RestController
@RequestMapping("/api/lounge-access")
public class LoungeAccessController {

    private final LoungeAccessRepository loungeAccessRepository;

    public LoungeAccessController(
            LoungeAccessRepository loungeAccessRepository
    ) {
        this.loungeAccessRepository = loungeAccessRepository;
    }

    @GetMapping
    public List<LoungeAccess> getAllAccess() {
        return loungeAccessRepository.findAll();
    }

    @PostMapping
    public LoungeAccess addAccess(@RequestBody LoungeAccess request) {
        return loungeAccessRepository.save(request);
    }
}