package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;

public record CreateLoungeRequest(
        @NotNull @Positive Integer terminalId,
        @NotBlank @Size(max = 255) String name,
        @Positive Integer capacity
) {}
