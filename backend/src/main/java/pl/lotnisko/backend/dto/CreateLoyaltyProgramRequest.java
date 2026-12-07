package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;


public record CreateLoyaltyProgramRequest(
        @NotNull @Positive Integer passengerId,
        @PositiveOrZero Integer points,
        @NotBlank @Size(max = 255) String cardNumber
) {}
