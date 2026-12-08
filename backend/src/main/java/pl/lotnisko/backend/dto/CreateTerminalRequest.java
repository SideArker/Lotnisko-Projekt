package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;

public record CreateTerminalRequest(
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 20) String terminalType,
        @NotBlank @Size(max = 20) String status
) {}
