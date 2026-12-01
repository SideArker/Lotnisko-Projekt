package pl.lotnisko.backend.model;

import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDate;

@Entity
@Table(
        name = "employee_certificates",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_employee_certificate_issue",
                columnNames = {
                        "employee_id", "certificate_id", "issue_date"
                }
        )
)
public class EmployeeCertificate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer employeeCertificateId;

    @ManyToOne
    @JoinColumn(name = "employee_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Employee employee;

    @ManyToOne
    @JoinColumn(name = "certificate_id", nullable = false)
    private Certificate certificate;

    @Column(nullable = false)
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