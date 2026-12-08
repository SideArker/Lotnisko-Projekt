package pl.lotnisko.backend.model;

import java.time.LocalDate;

public class EmployeeCertificate {

    private Integer employeeCertificateId;

    private Employee employee;

    private Certificate certificate;

    private LocalDate issueDate;

    private LocalDate expiryDate;

    public EmployeeCertificate() {
    }

    public Integer getEmployeeCertificateId() {
        return employeeCertificateId;
    }

    public void setEmployeeCertificateId(Integer employeeCertificateId) {
        this.employeeCertificateId = employeeCertificateId;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public Certificate getCertificate() {
        return certificate;
    }

    public void setCertificate(Certificate certificate) {
        this.certificate = certificate;
    }

    public LocalDate getIssueDate() {
        return issueDate;
    }

    public void setIssueDate(LocalDate issueDate) {
        this.issueDate = issueDate;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }
}