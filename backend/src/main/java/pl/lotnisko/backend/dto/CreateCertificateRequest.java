package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;

public record CreateCertificateRequest(
        @NotBlank @Size(max = 250) String name
) {}
