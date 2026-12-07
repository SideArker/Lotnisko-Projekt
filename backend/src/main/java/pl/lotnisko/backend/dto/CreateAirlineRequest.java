package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;

public record CreateAirlineRequest(
        @NotBlank @Pattern(regexp = "[A-Z0-9]{2}") String iataCode,
        @NotBlank @Pattern(regexp = "[A-Z]{3}") String icaoCode,
        @NotBlank @Size(max = 255) String name,
        @NotBlank @Size(max = 20) String emergencyPhoneNumber,
        @NotBlank @Size(min = 2, max = 2) String countryCode
) {}
