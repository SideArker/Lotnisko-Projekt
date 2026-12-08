package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

import java.time.Instant;

/**
 * actualDepartureTime may be sent only with status "departed", actualArrivalTime only with "arrived".
 * When omitted for those statuses, the current time is used.
 */
public record UpdateFlightStatusRequest(
        @NotBlank @Pattern(regexp = "scheduled|boarding|departed|arrived|delayed|cancelled|diverted") String status,
        Instant actualDepartureTime,
        Instant actualArrivalTime
) {}
