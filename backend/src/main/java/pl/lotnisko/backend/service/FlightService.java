package pl.lotnisko.backend.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateFlightRequest;
import pl.lotnisko.backend.dto.FlightResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.model.*;
import pl.lotnisko.backend.repository.FlightRepository;

import java.time.LocalDate;
import java.util.Locale;

@Service
public class FlightService {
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
