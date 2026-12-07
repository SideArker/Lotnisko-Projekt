package pl.lotnisko.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateLoungeVisitRequest;
import pl.lotnisko.backend.dto.LoungeVisitResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.model.Lounge;
import pl.lotnisko.backend.model.LoungeAccess;
import pl.lotnisko.backend.model.LoungeVisit;
import pl.lotnisko.backend.repository.LoungeVisitRepository;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

@Service
public class LoungeVisitService {
    private final LoungeVisitRepository repository;

    public LoungeVisitService(LoungeVisitRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<LoungeVisitResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(LoungeVisitResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeVisitResponse create(CreateLoungeVisitRequest request) {
        if (request.exitTime() != null && request.exitTime().isBefore(request.entryTime())) {
            badRequest("Exit must not be before entry");
        }
        if (!repository.lockAccess(request.accessId())) {
            badRequest("The specified access entitlement does not exist");
        }
        if (request.exitTime() == null && repository.countOpenVisitsByAccess(request.accessId()) > 0) {
            throw new ConflictException("This access entitlement already has an open visit");
        }
        lockLounge(request.loungeId());

        LocalDate entryDate = request.entryTime().atOffset(ZoneOffset.UTC).toLocalDate();
        var validity = repository.findValidityPeriod(request.accessId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified access entitlement does not exist"));
        if (entryDate.isBefore(validity.from()) || entryDate.isAfter(validity.until())) {
            badRequest("The access entitlement is not valid on the entry date");
        }
        if (request.exitTime() == null) {
            Integer limit = repository.findCapacity(request.loungeId());
            if (limit != null && repository.countOpenVisitsByLounge(request.loungeId()) >= limit) {
                throw new ConflictException("The lounge is full");
            }
        }
        LoungeVisit visit = new LoungeVisit();
        LoungeAccess access = new LoungeAccess();
        access.setAccessId(request.accessId());
        visit.setAccess(access);
        Lounge lounge = new Lounge();
        lounge.setLoungeId(request.loungeId());
        visit.setLounge(lounge);
        visit.setEntryTime(request.entryTime());
        visit.setExitTime(request.exitTime());
        return LoungeVisitResponse.from(repository.save(visit));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LoungeVisitResponse closeVisit(Integer visitId, Instant exitTime) {
        if (exitTime == null) {
            badRequest("Provide exitTime");
        }
        Integer loungeId = repository.findLoungeId(visitId).orElseThrow(LoungeVisitService::notFound);
        lockLounge(loungeId);
        if (!repository.lockVisit(visitId)) {
            throw notFound();
        }
        LoungeVisit visit = repository.findById(visitId).orElseThrow(LoungeVisitService::notFound);
        if (visit.getExitTime() != null) {
            throw new ConflictException("The visit is already closed");
        }
        if (exitTime.isBefore(visit.getEntryTime())) {
            badRequest("Exit must not be before entry");
        }
        return LoungeVisitResponse.from(repository.closeVisit(visitId, exitTime));
    }

    private void lockLounge(Integer loungeId) {
        if (!repository.lockLounge(loungeId)) {
            badRequest("The specified lounge does not exist");
        }
    }

    private static ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Visit not found");
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
