package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateLoungeAccessRequest(
        @NotNull @Positive Integer passengerId,
        @Pattern(regexp = "loyalty|business_class|paid|other") String accessType,
        @NotNull LocalDate validFrom,
        @NotNull LocalDate validUntil
) {}
