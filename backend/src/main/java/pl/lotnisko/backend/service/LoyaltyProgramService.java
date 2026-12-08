package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.dto.CreateLoyaltyProgramRequest;
import pl.lotnisko.backend.dto.LoyaltyProgramResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.LoyaltyProgram;
import pl.lotnisko.backend.model.Passenger;
import pl.lotnisko.backend.repository.LoyaltyProgramRepository;


@Service
public class LoyaltyProgramService {
    private final LoyaltyProgramRepository repository;

    public LoyaltyProgramService(LoyaltyProgramRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<LoyaltyProgramResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(LoyaltyProgramResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional
    public LoyaltyProgramResponse create(CreateLoyaltyProgramRequest request) {
        LoyaltyProgram card = new LoyaltyProgram();
        Passenger passenger = new Passenger();
        passenger.setPassengerId(request.passengerId());
        card.setPassenger(passenger);
        card.setPoints(request.points() == null ? 0 : request.points());
        card.setCardNumber(request.cardNumber());

        if (!repository.passengerExists(request.passengerId())) {
            badRequest("The specified passenger does not exist");
        }
        try {
            return LoyaltyProgramResponse.from(repository.save(card));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("The passenger already has a card or the card number is already in use", exception);
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
