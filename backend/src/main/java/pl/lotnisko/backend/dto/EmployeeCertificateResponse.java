package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.EmployeeCertificate;
import java.time.LocalDate;

public record EmployeeCertificateResponse(Integer employeeCertificateId, Integer employeeId, Integer certificateId, LocalDate issueDate, LocalDate expiryDate) {
    public static EmployeeCertificateResponse from(EmployeeCertificate assignment) {
        return new EmployeeCertificateResponse(assignment.getEmployeeCertificateId(), assignment.getEmployee().getEmployeeId(), assignment.getCertificate().getCertificateId(), assignment.getIssueDate(), assignment.getExpiryDate());
    }
}
