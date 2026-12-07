package pl.lotnisko.backend.model;

import java.time.Instant;

public class FlightCrew {

    private Integer flightCrewId;

    private Flight flight;

    private Employee employee;

    private String role;

    private Instant dutyStart;

    private Instant dutyEnd;

    private String status = "assigned";

    public FlightCrew() {
    }

    public Integer getFlightCrewId() {
        return flightCrewId;
    }

    public void setFlightCrewId(Integer flightCrewId) {
        this.flightCrewId = flightCrewId;
    }

    public Flight getFlight() {
        return flight;
    }

    public void setFlight(Flight flight) {
        this.flight = flight;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Instant getDutyStart() {
        return dutyStart;
    }

    public void setDutyStart(Instant dutyStart) {
        this.dutyStart = dutyStart;
    }

    public Instant getDutyEnd() {
        return dutyEnd;
    }

    public void setDutyEnd(Instant dutyEnd) {
        this.dutyEnd = dutyEnd;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}