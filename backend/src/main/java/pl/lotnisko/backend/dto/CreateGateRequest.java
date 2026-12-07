package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;

public record CreateGateRequest(
        @NotNull @Positive Integer terminalId,
        @NotBlank @Size(max = 255) String name,
        @Pattern(regexp = "open|closed|maintenance") String status
) {}
