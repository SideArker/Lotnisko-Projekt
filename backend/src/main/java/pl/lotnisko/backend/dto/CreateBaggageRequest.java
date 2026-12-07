package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.util.UUID;

public record CreateBaggageRequest(
        @NotNull UUID ticketId,
        @NotBlank @Size(max = 255) String tagNumber,
        @NotNull @DecimalMin(value = "0", inclusive = false) @DecimalMax("999.99") BigDecimal weightKg,
        @Pattern(regexp = "checked|cabin|special") String baggageType,
        @Pattern(regexp = "registered|loaded|in_transit|arrived|lost") String status
) {}
