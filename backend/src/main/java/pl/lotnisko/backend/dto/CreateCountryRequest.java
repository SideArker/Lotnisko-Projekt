package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;

public record CreateCountryRequest(
        @NotBlank @Size(min = 2, max = 2) String countryCode,
        @NotBlank @Size(max = 255) String name,
        @Size(max = 8) String phonePrefix
) {}
