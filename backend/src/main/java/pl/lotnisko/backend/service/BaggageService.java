package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.dto.CreateBaggageRequest;
import pl.lotnisko.backend.dto.BaggageResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.Baggage;
import pl.lotnisko.backend.model.Ticket;
import pl.lotnisko.backend.repository.BaggageRepository;
import java.math.RoundingMode;

@Service
public class BaggageService {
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
        if (!repository.ticketExists(request.ticketId().toString())) {
            badRequest("The specified ticket does not exist");
        }
        try {
            return BaggageResponse.from(repository.save(baggage));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This baggage tag number is already in use", exception);
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
