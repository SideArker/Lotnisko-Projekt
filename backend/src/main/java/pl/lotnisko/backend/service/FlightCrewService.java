package pl.lotnisko.backend.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateFlightCrewRequest;
import pl.lotnisko.backend.dto.FlightCrewResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.model.Employee;
import pl.lotnisko.backend.model.Flight;
import pl.lotnisko.backend.model.FlightCrew;
import pl.lotnisko.backend.repository.FlightCrewRepository;

@Service
public class FlightCrewService {
    private final FlightCrewRepository repository;

    public FlightCrewService(FlightCrewRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResponse<FlightCrewResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = repository.findPage(page, size).stream().map(FlightCrewResponse::from).toList();
        return PageResponse.of(page, size, content, repository.countAll());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public FlightCrewResponse create(CreateFlightCrewRequest request) {
        if (!request.dutyEnd().isAfter(request.dutyStart())) {
            badRequest("Duty end must be after duty start");
        }
        String status = request.status() == null ? "assigned" : request.status();
        if (!repository.lockFlight(request.flightId())) {
            badRequest("The specified flight does not exist");
        }
        if (!repository.lockEmployee(request.employeeId())) {
            badRequest("The specified employee does not exist");
        }
        if (!"ground_staff".equals(request.role()) && !repository.matchesAirline(request.flightId(), request.employeeId())) {
            badRequest("Flight crew must belong to the aircraft airline");
        }
        if (!"cancelled".equals(status) && repository.hasOverlappingDuty(request.employeeId(), request.dutyStart(), request.dutyEnd())) {
            throw new ConflictException("The employee already has an overlapping duty");
        }
        FlightCrew assignment = new FlightCrew();
        Flight flight = new Flight();
        flight.setFlightId(request.flightId());
        assignment.setFlight(flight);
        Employee employee = new Employee();
        employee.setEmployeeId(request.employeeId());
        assignment.setEmployee(employee);
        assignment.setRole(request.role());
        assignment.setDutyStart(request.dutyStart());
        assignment.setDutyEnd(request.dutyEnd());
        assignment.setStatus(status);
        try {
            return FlightCrewResponse.from(repository.save(assignment));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("The employee is already assigned to this flight", exception);
        }
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
