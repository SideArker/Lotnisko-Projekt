package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.LoungeVisit;
import java.time.Instant;

public record LoungeVisitResponse(Integer visitId, Integer accessId, Integer loungeId,
                                  Instant entryTime, Instant exitTime) {
    public static LoungeVisitResponse from(LoungeVisit visit) {
        return new LoungeVisitResponse(visit.getVisitId(), visit.getAccess().getAccessId(),
                visit.getLounge().getLoungeId(), visit.getEntryTime(), visit.getExitTime());
    }
}
