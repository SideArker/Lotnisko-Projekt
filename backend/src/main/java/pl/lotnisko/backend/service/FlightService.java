package pl.lotnisko.backend.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateFlightRequest;
import pl.lotnisko.backend.dto.FlightResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.dto.UpdateFlightGateRequest;
import pl.lotnisko.backend.dto.UpdateFlightStatusRequest;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.model.*;
import pl.lotnisko.backend.repository.FlightRepository;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Service
public class FlightService {
    private static final StatusTransitions STATUS_TRANSITIONS = new StatusTransitions("flight", Map.of(
            "scheduled", Set.of("boarding", "delayed", "cancelled"),
            "delayed", Set.of("scheduled", "boarding", "cancelled"),
            "boarding", Set.of("departed", "delayed", "cancelled"),
            "departed", Set.of("arrived", "diverted"),
            "arrived", Set.of(),
            "cancelled", Set.of(),
            "diverted", Set.of()
    ));
    private static final Set<String> GATE_CHANGE_ALLOWED = Set.of("scheduled", "delayed", "boarding");
    private static final Duration CLOCK_TOLERANCE = Duration.ofMinutes(5);

    private final FlightRepository flightRepository;

    public FlightService(FlightRepository flightRepository) {
        this.flightRepository = flightRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<FlightResponse> flightSearch(String from, String to, LocalDate date, int page, int size) {
        PageLimits.validate(page, size);
        String origin = normalizeAirportCode(from, "from");
        String destination = normalizeAirportCode(to, "to");
        if (origin != null && origin.equals(destination)) {
            badRequest("from and to must be different airports");
        }
        var content = flightRepository.search(origin, destination, date, page, size)
                .stream().map(FlightResponse::from).toList();
        return PageResponse.of(page, size, content, flightRepository.countSearch(origin, destination, date));
    }

    @Transactional
    public FlightResponse createFlight(CreateFlightRequest request) {
        if (request.originAirportId().equals(request.destinationAirportId())) {
            badRequest("Origin and destination airports must be different");
        }
        if (!request.arrivalTime().isAfter(request.departureTime())) {
            badRequest("Arrival must be after departure");
        }
        if (request.actualDepartureTime() != null && request.actualArrivalTime() != null
                && request.actualArrivalTime().isBefore(request.actualDepartureTime())) {
            badRequest("Actual arrival must not be before actual departure");
        }
        if (!flightRepository.aircraftExists(request.aircraftId())) {
            badRequest("The specified object does not exist: aircraft");
        }
        if (!flightRepository.airportExists(request.originAirportId())) {
            badRequest("The specified object does not exist: origin airport");
        }
        if (!flightRepository.airportExists(request.destinationAirportId())) {
            badRequest("The specified object does not exist: destination airport");
        }
        if (request.gateId() != null && !flightRepository.gateExists(request.gateId())) {
            badRequest("The specified object does not exist: gate");
        }

        Flight flight = new Flight();
        Aircraft aircraft = new Aircraft();
        aircraft.setAircraftId(request.aircraftId());
        flight.setAircraft(aircraft);
        Airport origin = new Airport();
        origin.setAirportId(request.originAirportId());
        flight.setOriginAirport(origin);
        Airport destination = new Airport();
        destination.setAirportId(request.destinationAirportId());
        flight.setDestinationAirport(destination);
        if (request.gateId() != null) {
            Gate gate = new Gate();
            gate.setGateId(request.gateId());
            flight.setGate(gate);
        }
        flight.setFlightNumber(request.flightNumber());
        flight.setDepartureTime(request.departureTime());
        flight.setArrivalTime(request.arrivalTime());
        flight.setActualDepartureTime(request.actualDepartureTime());
        flight.setActualArrivalTime(request.actualArrivalTime());
        flight.setStatus(request.status() == null ? "scheduled" : request.status());
        try {
            return FlightResponse.from(flightRepository.save(flight));
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("A flight with this number and departure time already exists", exception);
        }
    }

    @Transactional(readOnly = true)
    public FlightResponse getFlightById(Integer id) {
        return FlightResponse.from(flightRepository.findById(id).orElseThrow(() -> notFound(id)));
    }

    @Transactional
    public FlightResponse updateStatus(Integer id, UpdateFlightStatusRequest request) {
        Flight flight = flightRepository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        String next = request.status();
        STATUS_TRANSITIONS.check(flight.getStatus(), next);
        if (request.actualDepartureTime() != null && !"departed".equals(next)) {
            badRequest("actualDepartureTime can only be set together with status departed");
        }
        if (request.actualArrivalTime() != null && !"arrived".equals(next)) {
            badRequest("actualArrivalTime can only be set together with status arrived");
        }

        Instant now = Instant.now().truncatedTo(ChronoUnit.MICROS);
        Instant actualDeparture = flight.getActualDepartureTime();
        Instant actualArrival = flight.getActualArrivalTime();
        if ("departed".equals(next)) {
            actualDeparture = request.actualDepartureTime() == null
                    ? now : request.actualDepartureTime().truncatedTo(ChronoUnit.MICROS);
            rejectFutureTime(actualDeparture, now, "Actual departure");
        }
        if ("arrived".equals(next)) {
            actualArrival = request.actualArrivalTime() == null
                    ? now : request.actualArrivalTime().truncatedTo(ChronoUnit.MICROS);
            rejectFutureTime(actualArrival, now, "Actual arrival");
            if (actualDeparture != null && actualArrival.isBefore(actualDeparture)) {
                badRequest("Actual arrival must not be before actual departure");
            }
        }
        if ("boarding".equals(next)) {
            requireOpenGate(flight);
        }
        flightRepository.updateStatus(id, next, actualDeparture, actualArrival);
        return getFlightById(id);
    }

    @Transactional
    public FlightResponse updateGate(Integer id, UpdateFlightGateRequest request) {
        Flight flight = flightRepository.findByIdForUpdate(id).orElseThrow(() -> notFound(id));
        if (!GATE_CHANGE_ALLOWED.contains(flight.getStatus())) {
            throw new ConflictException("The gate cannot be changed for a flight with status " + flight.getStatus());
        }
        Integer gateId = request.gateId();
        Integer currentGateId = flight.getGate() == null ? null : flight.getGate().getGateId();
        if (Objects.equals(gateId, currentGateId)) {
            throw new ConflictException(gateId == null
                    ? "The flight has no gate assigned"
                    : "The flight is already assigned to this gate");
        }
        if (gateId == null && "boarding".equals(flight.getStatus())) {
            throw new ConflictException("The gate cannot be removed while the flight is boarding");
        }
        if (gateId != null) {
            String gateStatus = flightRepository.lockGateStatus(gateId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                            "The specified object does not exist: gate"));
            if (!"open".equals(gateStatus)) {
                throw new ConflictException("The gate is not open (status: " + gateStatus + ")");
            }
        }
        flightRepository.updateGate(id, gateId);
        return getFlightById(id);
    }

    /** Boarding needs an assigned, open gate. Locks the gate row after the flight row, as updateGate does. */
    private void requireOpenGate(Flight flight) {
        if (flight.getGate() == null) {
            throw new ConflictException("A gate must be assigned before boarding");
        }
        String gateStatus = flightRepository.lockGateStatus(flight.getGate().getGateId())
                .orElseThrow(() -> new IllegalStateException("The gate assigned to the flight does not exist"));
        if (!"open".equals(gateStatus)) {
            throw new ConflictException("Boarding cannot start at a gate that is not open (status: " + gateStatus + ")");
        }
    }

    private static void rejectFutureTime(Instant time, Instant now, String label) {
        if (time.isAfter(now.plus(CLOCK_TOLERANCE))) {
            badRequest(label + " cannot be in the future");
        }
    }

    private static ResourceNotFoundException notFound(Integer id) {
        return new ResourceNotFoundException("Flight not found: " + id);
    }

    private static String normalizeAirportCode(String code, String parameterName) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String cleaned = code.trim().toUpperCase(Locale.ROOT);
        if (!cleaned.matches("[A-Z]{3}")) {
            badRequest(parameterName + " must be a 3-letter airport code, got: " + cleaned);
        }
        return cleaned;
    }

    private static void badRequest(String message) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
