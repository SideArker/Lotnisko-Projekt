package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;

public record CreateAircraftRequest(
        @NotNull @Positive Integer airlineId,
        @NotBlank @Size(max = 255) String model,
        @NotBlank @Size(max = 255) String registration,
        @NotNull @Positive Integer seats
) {}
