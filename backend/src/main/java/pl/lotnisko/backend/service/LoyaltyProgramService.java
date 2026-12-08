package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.dto.CreateLoyaltyProgramRequest;
import pl.lotnisko.backend.dto.LoyaltyProgramResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.dto.AddLoyaltyPointsRequest;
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

    @Transactional(readOnly = true)
    public LoyaltyProgramResponse getById(Integer id) {
        return LoyaltyProgramResponse.from(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional
    public LoyaltyProgramResponse addPoints(Integer id, AddLoyaltyPointsRequest request) {
        if (request.points() == 0) {
            badRequest("Points must not be 0");
        }
        if (!repository.addPoints(id, request.points())) {
            repository.findById(id).orElseThrow(() -> notFound(id));
            throw new ConflictException("Not enough points on the card");
        }
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Loyalty card not found: " + id);
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
