package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateEmployeeRequest(
        @Positive Integer airlineId,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotBlank @Size(max = 100) String position,
        @NotBlank @Size(max = 20) String phoneNumber,
        @NotBlank @Email @Size(max = 255) String email,
        @NotNull LocalDate dateOfBirth,
        @NotNull LocalDate dateOfEmployment
) {}
