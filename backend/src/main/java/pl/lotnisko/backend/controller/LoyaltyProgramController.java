package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.LoyaltyProgram;
import pl.lotnisko.backend.repository.LoyaltyProgramRepository;

import java.util.List;

@RestController
@RequestMapping("/api/loyalty-program")
public class LoyaltyProgramController {

    private final LoyaltyProgramRepository loyaltyProgramRepository;

    public LoyaltyProgramController(
            LoyaltyProgramRepository loyaltyProgramRepository
    ) {
        this.loyaltyProgramRepository = loyaltyProgramRepository;
    }

    @GetMapping
    public List<LoyaltyProgram> getAllCards() {
        return loyaltyProgramRepository.findAll();
    }

    @PostMapping
    public LoyaltyProgram addCard(@RequestBody LoyaltyProgram request) {
        return loyaltyProgramRepository.save(request);
    }
}