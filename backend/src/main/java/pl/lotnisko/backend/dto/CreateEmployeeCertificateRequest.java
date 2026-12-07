package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record CreateEmployeeCertificateRequest(
        @NotNull @Positive Integer employeeId,
        @NotNull @Positive Integer certificateId,
        @NotNull LocalDate issueDate,
        LocalDate expiryDate
) {}
