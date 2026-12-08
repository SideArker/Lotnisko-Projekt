package pl.lotnisko.backend.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DuplicateKeyException;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.dto.CreateEmployeeRequest;
import pl.lotnisko.backend.dto.EmployeeResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.model.Employee;
import pl.lotnisko.backend.model.Airline;
import pl.lotnisko.backend.repository.EmployeeRepository;

import java.util.Objects;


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

    @Transactional(readOnly = true)
    public EmployeeResponse getById(Integer id) {
        return EmployeeResponse.from(repository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional
    public EmployeeResponse update(Integer id, CreateEmployeeRequest request) {
        if (!repository.lockById(id)) {
            throw notFound(id);
        }
        Employee employee = repository.findById(id).orElseThrow(() -> notFound(id));
        if (!request.dateOfEmployment().isAfter(request.dateOfBirth())) {
            badRequest("The employment date must be after the date of birth");
        }
        if (request.airlineId() != null && !repository.airlineExists(request.airlineId())) {
            badRequest("The specified airline does not exist");
        }
        Integer currentAirlineId = employee.getAirline() == null ? null : employee.getAirline().getAirlineId();
        if (!Objects.equals(currentAirlineId, request.airlineId()) && repository.countActiveAirlineDuties(id) > 0) {
            throw new ConflictException("The airline cannot be changed while the employee has active flight duties");
        }

        if (request.airlineId() == null) {
            employee.setAirline(null);
        } else {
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
        try {
            repository.update(employee);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This employee email address is already in use", exception);
        }
        return getById(id);
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Employee not found: " + id);
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
