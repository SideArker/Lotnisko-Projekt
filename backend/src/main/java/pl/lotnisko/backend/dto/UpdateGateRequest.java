package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Gate status is changed with PATCH /api/gates/{id}/status. */
public record UpdateGateRequest(
        @NotNull @Positive Integer terminalId,
        @NotBlank @Size(max = 255) String name
) {}
