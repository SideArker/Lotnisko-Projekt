package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Lounge;
import pl.lotnisko.backend.service.LoungeService;

import java.util.List;

@RestController
@RequestMapping("/api/lounges")
public class LoungeController {

    private final LoungeService loungeService;

    public LoungeController(LoungeService loungeService) {
        this.loungeService = loungeService;
    }

    @GetMapping
    public List<Lounge> getAllLounges() {
        return loungeService.findAll();
    }

    @PostMapping
    public Lounge addLounge(@RequestBody Lounge request) {
        return loungeService.save(request);
    }
}