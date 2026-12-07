package pl.lotnisko.backend.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import pl.lotnisko.backend.dto.CreateEmployeeCertificateRequest;
import pl.lotnisko.backend.dto.EmployeeCertificateResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.service.EmployeeCertificateService;

@RestController
@RequestMapping("/api/employee-certificates")
public class EmployeeCertificateController {
    private final EmployeeCertificateService service;

    public EmployeeCertificateController(EmployeeCertificateService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<EmployeeCertificateResponse> findAll(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.findAll(page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeCertificateResponse create(@Valid @RequestBody CreateEmployeeCertificateRequest request) {
        return service.create(request);
    }
}
