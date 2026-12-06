package pl.lotnisko.backend.controller;

import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.model.EmployeeCertificate;
import pl.lotnisko.backend.repository.EmployeeCertificateRepository;

import java.util.List;

@RestController
@RequestMapping("/api/employee-certificates")
public class EmployeeCertificateController {

    private final EmployeeCertificateRepository employeeCertificateRepository;

    public EmployeeCertificateController(
            EmployeeCertificateRepository employeeCertificateRepository
    ) {
        this.employeeCertificateRepository = employeeCertificateRepository;
    }

    @GetMapping
    public List<EmployeeCertificate> getAllEmployeeCertificates() {
        return employeeCertificateRepository.findAll();
    }

    @PostMapping
    public EmployeeCertificate addEmployeeCertificate(
            @RequestBody EmployeeCertificate request
    ) {
        return employeeCertificateRepository.save(request);
    }
}