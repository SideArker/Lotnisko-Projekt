package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.dto.CreateEmployeeCertificateRequest;
import pl.lotnisko.backend.dto.EmployeeCertificateResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.EmployeeCertificate;
import pl.lotnisko.backend.model.Employee;
import pl.lotnisko.backend.model.Certificate;
import pl.lotnisko.backend.repository.EmployeeCertificateRepository;


@Service
public class EmployeeCertificateService {
    private final EmployeeCertificateRepository repository;

    public EmployeeCertificateService(EmployeeCertificateRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeCertificateResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(EmployeeCertificateResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional
    public EmployeeCertificateResponse create(CreateEmployeeCertificateRequest request) {
        EmployeeCertificate assignment = new EmployeeCertificate();
        Employee employee = new Employee();
        employee.setEmployeeId(request.employeeId());
        assignment.setEmployee(employee);
        Certificate certificate = new Certificate();
        certificate.setCertificateId(request.certificateId());
        assignment.setCertificate(certificate);
        assignment.setIssueDate(request.issueDate());
        assignment.setExpiryDate(request.expiryDate());
        if (request.expiryDate() != null && request.expiryDate().isBefore(request.issueDate())) {
            badRequest("Expiry must not be before the issue date");
        }
        if (!repository.employeeExists(request.employeeId())) {
            badRequest("The specified employee does not exist");
        }
        if (!repository.certificateExists(request.certificateId())) {
            badRequest("The specified certificate does not exist");
        }
        try {
            return EmployeeCertificateResponse.from(repository.save(assignment));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This certificate issuance is already recorded", exception);
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
