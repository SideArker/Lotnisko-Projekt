package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public record CreateFlightRequest(
        @NotNull @Positive Integer aircraftId,
        @NotBlank @Size(max = 10) String flightNumber,
        @NotNull @Positive Integer originAirportId,
        @NotNull @Positive Integer destinationAirportId,
        @NotNull Instant departureTime,
        @NotNull Instant arrivalTime,
        Instant actualDepartureTime,
        Instant actualArrivalTime,
        @Pattern(regexp = "scheduled|boarding|departed|arrived|delayed|cancelled|diverted") String status,
        @Positive Integer gateId
) {}
