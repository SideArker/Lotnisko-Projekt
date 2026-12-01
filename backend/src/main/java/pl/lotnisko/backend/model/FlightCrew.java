package pl.lotnisko.backend.model;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(
        name = "flight_crew",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_crew_member_per_flight",
                columnNames = {"flight_id", "employee_id"}
        )
)
public class FlightCrew {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer flightCrewId;

    @ManyToOne
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @ManyToOne
    @JoinColumn(name = "employee_id", nullable = false)
    private Employee employee;

    @Column(nullable = false, length = 20)
    private String role;

    @Column(nullable = false)
    private Instant dutyStart;

    @Column(nullable = false)
    private Instant dutyEnd;

    @Column(nullable = false, length = 20)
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