package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.dto.CreateBaggageRequest;
import pl.lotnisko.backend.dto.BaggageResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.dto.UpdateStatusRequest;
import pl.lotnisko.backend.model.Baggage;
import pl.lotnisko.backend.model.Ticket;
import pl.lotnisko.backend.repository.BaggageRepository;
import java.math.RoundingMode;
import java.util.Map;
import java.util.Set;

@Service
public class BaggageService {
    private static final StatusTransitions STATUS_TRANSITIONS = new StatusTransitions("baggage", Map.of(
            "registered", Set.of("loaded", "lost"),
            "loaded", Set.of("registered", "in_transit", "lost"),
            "in_transit", Set.of("arrived", "lost"),
            "arrived", Set.of(),
            "lost", Set.of("arrived")
    ));

    private final BaggageRepository repository;

    public BaggageService(BaggageRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<BaggageResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(BaggageResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional
    public BaggageResponse create(CreateBaggageRequest request) {
        Baggage baggage = new Baggage();
        Ticket ticket = new Ticket();
        ticket.setTicketId(request.ticketId());
        baggage.setTicket(ticket);
        baggage.setTagNumber(request.tagNumber());
        baggage.setWeightKg(request.weightKg());
        baggage.setBaggageType(request.baggageType() == null ? "checked" : request.baggageType());
        baggage.setStatus(request.status() == null ? "registered" : request.status());
        try {
            baggage.setWeightKg(baggage.getWeightKg().setScale(2, RoundingMode.UNNECESSARY));
        } catch (ArithmeticException exception) {
            badRequest("Weight must have no more than 2 decimal places");
        }
        String ticketStatus = repository.lockTicketStatus(request.ticketId().toString())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified ticket does not exist"));
        if ("cancelled".equals(ticketStatus)) {
            throw new ConflictException("Baggage cannot be added to a cancelled ticket");
        }
        try {
            return BaggageResponse.from(repository.save(baggage));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This baggage tag number is already in use", exception);
        }
    }

    @Transactional(readOnly = true)
    public BaggageResponse getById(Integer id) {
        return BaggageResponse.from(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional
    public BaggageResponse updateStatus(Integer id, UpdateStatusRequest request) {
        if (!repository.lockById(id)) {
            throw notFound(id);
        }
        Baggage baggage = repository.findById(id).orElseThrow(() -> notFound(id));
        STATUS_TRANSITIONS.check(baggage.getStatus(), request.status());
        repository.updateStatus(id, request.status());
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Baggage not found: " + id);
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
