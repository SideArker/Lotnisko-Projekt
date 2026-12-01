package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.Baggage;
import pl.lotnisko.backend.repository.BaggageRepository;

import java.util.List;

@RestController
@RequestMapping("/api/baggage")
public class BaggageController {

    private final BaggageRepository baggageRepository;

    public BaggageController(BaggageRepository baggageRepository) {
        this.baggageRepository = baggageRepository;
    }

    @GetMapping
    public List<Baggage> getAllBaggage() {
        return baggageRepository.findAll();
    }

    @PostMapping
    public Baggage addBaggage(@RequestBody Baggage request) {
        return baggageRepository.save(request);
    }
}