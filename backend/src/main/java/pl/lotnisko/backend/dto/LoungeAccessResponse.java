package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.LoungeAccess;
import java.time.LocalDate;

public record LoungeAccessResponse(Integer accessId, Integer passengerId, String accessType, LocalDate validFrom, LocalDate validUntil) {
    public static LoungeAccessResponse from(LoungeAccess access) {
        return new LoungeAccessResponse(access.getAccessId(), access.getPassenger().getPassengerId(), access.getAccessType(), access.getValidFrom(), access.getValidUntil());
    }
}
