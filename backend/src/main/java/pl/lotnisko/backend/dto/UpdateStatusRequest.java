package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Status change for baggage, crew assignments and gates. Allowed values are checked by the service. */
public record UpdateStatusRequest(@NotBlank @Size(max = 20) String status) {}
