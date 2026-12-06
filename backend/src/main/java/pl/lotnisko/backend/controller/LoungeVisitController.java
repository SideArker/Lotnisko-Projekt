package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.LoungeVisit;
import pl.lotnisko.backend.repository.LoungeVisitRepository;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/lounge-visits")
public class LoungeVisitController {

    private final LoungeVisitRepository loungeVisitRepository;

    public LoungeVisitController(
            LoungeVisitRepository loungeVisitRepository
    ) {
        this.loungeVisitRepository = loungeVisitRepository;
    }

    @GetMapping
    public List<LoungeVisit> getAllVisits() {
        return loungeVisitRepository.findAll();
    }

    @PostMapping
    public LoungeVisit addVisit(@RequestBody LoungeVisit request) {
        return loungeVisitRepository.save(request);
    }

    @PatchMapping("/{visitId}/exit")
    public LoungeVisit closeVisit(
            @PathVariable("visitId") Integer visitId,
            @RequestParam("exitTime") Instant exitTime
    ) {
        return loungeVisitRepository.closeVisit(visitId, exitTime);
    }
}