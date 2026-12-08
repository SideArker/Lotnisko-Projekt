package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.FlightCrew;
import java.time.Instant;

public record FlightCrewResponse(Integer flightCrewId, Integer flightId, Integer employeeId,
                                 String role, Instant dutyStart, Instant dutyEnd, String status) {
    public static FlightCrewResponse from(FlightCrew assignment) {
        return new FlightCrewResponse(assignment.getFlightCrewId(), assignment.getFlight().getFlightId(),
                assignment.getEmployee().getEmployeeId(), assignment.getRole(), assignment.getDutyStart(),
                assignment.getDutyEnd(), assignment.getStatus());
    }
}
