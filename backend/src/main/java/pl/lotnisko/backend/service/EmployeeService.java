package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.dto.CreateEmployeeRequest;
import pl.lotnisko.backend.dto.EmployeeResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.Employee;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.repository.EmployeeRepository;


@Service
public class EmployeeService {
    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<EmployeeResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(EmployeeResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional
    public EmployeeResponse create(CreateEmployeeRequest request) {
        Employee employee = new Employee();
        if (request.airlineId() != null) {
            Airline airline = new Airline();
            airline.setAirlineId(request.airlineId());
            employee.setAirline(airline);
        }
        employee.setFirstName(request.firstName());
        employee.setLastName(request.lastName());
        employee.setPosition(request.position());
        employee.setPhoneNumber(request.phoneNumber());
        employee.setEmail(request.email());
        employee.setDateOfBirth(request.dateOfBirth());
        employee.setDateOfEmployment(request.dateOfEmployment());
        if (!request.dateOfEmployment().isAfter(request.dateOfBirth())) {
            badRequest("The employment date must be after the date of birth");
        }
        if (request.airlineId() != null && !repository.airlineExists(request.airlineId())) {
            badRequest("The specified airline does not exist");
        }
        try {
            return EmployeeResponse.from(repository.save(employee));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This employee email address is already in use", exception);
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
