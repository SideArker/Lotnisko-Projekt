package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record CreateFlightCrewRequest(
        @NotNull @Positive Integer flightId,
        @NotNull @Positive Integer employeeId,
        @NotBlank @Pattern(regexp = "captain|first_officer|cabin_crew|ground_staff") String role,
        @NotNull Instant dutyStart,
        @NotNull Instant dutyEnd,
        @Pattern(regexp = "assigned|confirmed|completed|cancelled") String status
) {}
