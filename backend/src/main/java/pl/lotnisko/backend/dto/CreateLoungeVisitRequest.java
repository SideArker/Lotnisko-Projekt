package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record CreateLoungeVisitRequest(
        @NotNull @Positive Integer accessId,
        @NotNull @Positive Integer loungeId,
        @NotNull Instant entryTime,
        Instant exitTime
) {}
