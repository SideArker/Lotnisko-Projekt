package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.dto.CreateLoungeAccessRequest;
import pl.lotnisko.backend.dto.LoungeAccessResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.LoungeAccess;
import pl.lotnisko.backend.model.Passenger;
import pl.lotnisko.backend.repository.LoungeAccessRepository;


@Service
public class LoungeAccessService {
    private final LoungeAccessRepository repository;

    public LoungeAccessService(LoungeAccessRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<LoungeAccessResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(LoungeAccessResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeAccessResponse create(CreateLoungeAccessRequest request) {
        LoungeAccess access = new LoungeAccess();
        Passenger passenger = new Passenger();
        passenger.setPassengerId(request.passengerId());
        access.setPassenger(passenger);
        access.setAccessType(request.accessType() == null ? "loyalty" : request.accessType());
        access.setValidFrom(request.validFrom());
        access.setValidUntil(request.validUntil());
        if (request.validUntil().isBefore(request.validFrom())) {
            badRequest("Provide a valid access period");
        }
        if (!repository.lockPassenger(request.passengerId())) {
            badRequest("The specified passenger does not exist");
        }
        if (repository.hasOverlap(request.passengerId(), request.validFrom(), request.validUntil())) {
            throw new ConflictException("The access period overlaps another entitlement for this passenger");
        }

        return LoungeAccessResponse.from(repository.save(access));
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
