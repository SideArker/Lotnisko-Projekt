package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.Employee;
import java.time.LocalDate;

public record EmployeeResponse(Integer employeeId, Integer airlineId, String firstName, String lastName, String position, LocalDate dateOfEmployment) {
    public static EmployeeResponse from(Employee employee) {
        return new EmployeeResponse(employee.getEmployeeId(), employee.getAirline() == null ? null : employee.getAirline().getAirlineId(), employee.getFirstName(), employee.getLastName(), employee.getPosition(), employee.getDateOfEmployment());
    }
}
