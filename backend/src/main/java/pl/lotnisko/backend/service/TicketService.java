package pl.lotnisko.backend.service;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateTicketRequest;
import pl.lotnisko.backend.dto.TicketResponse;
import pl.lotnisko.backend.dto.PageResponse;
import pl.lotnisko.backend.exception.ConflictException;
import pl.lotnisko.backend.exception.ResourceNotFoundException;
import pl.lotnisko.backend.model.Flight;
import pl.lotnisko.backend.model.Passenger;
import pl.lotnisko.backend.model.Ticket;
import pl.lotnisko.backend.repository.FlightRepository;
import pl.lotnisko.backend.repository.PassengerRepository;
import pl.lotnisko.backend.repository.TicketRepository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class TicketService {
    /** Flight statuses after which a ticket can no longer be cancelled. */
    private static final Set<String> NO_CANCEL_FLIGHT_STATUSES = Set.of("boarding", "departed", "arrived", "diverted");
    /** Flight statuses in which tickets can still be sold. */
    private static final Set<String> SALE_FLIGHT_STATUSES = Set.of("scheduled", "delayed");

    private final TicketRepository ticketRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;

    public TicketService(
            TicketRepository ticketRepository,
            FlightRepository flightRepository,
            PassengerRepository passengerRepository
    ) {
        this.ticketRepository = ticketRepository;
        this.flightRepository = flightRepository;
        this.passengerRepository = passengerRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<TicketResponse> findAll(int page, int size) {
        PageLimits.validate(page, size);
        var content = ticketRepository.findPage(page, size).stream().map(TicketResponse::from).toList();
        return PageResponse.of(page, size, content, ticketRepository.countAll());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Ticket createTicket(CreateTicketRequest request) {
        if (request.getTravelClass() == null
                || !List.of(
                "economy", "premium_economy", "business", "first"
        ).contains(request.getTravelClass())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid travel class"
            );
        }

        Flight flight = flightRepository
                .findByIdForUpdate(request.getFlightId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified flight does not exist"));

        Passenger passenger = passengerRepository
                .findById(request.getPassengerId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "The specified passenger does not exist"));

        if (!SALE_FLIGHT_STATUSES.contains(flight.getStatus())) {
            throw new ConflictException(
                    "Tickets cannot be sold for a flight with status " + flight.getStatus()
            );
        }

        if (ticketRepository.existsByFlightIdAndSeatNumber(
                request.getFlightId(),
                request.getSeatNumber()
        )) {
            throw new ConflictException("Seat is already taken");
        }

        if (ticketRepository.existsByFlightAndPassenger(
                request.getFlightId(),
                request.getPassengerId()
        )) {
            throw new ConflictException(
                    "The passenger already has a ticket for this flight"
            );
        }

        // Shared lock on the aircraft: AircraftService.update cannot lower the seat count until this sale commits.
        int seats = flightRepository.lockAircraftSeats(flight.getAircraft().getAircraftId());
        if (ticketRepository.countActiveByFlight(
                request.getFlightId()
        ) >= seats) {
            throw new ConflictException(
                    "No seats are available on this aircraft"
            );
        }

        Ticket ticket = new Ticket();
        ticket.setPassenger(passenger);
        ticket.setFlight(flight);
        ticket.setPrice(BigDecimal.ZERO);
        ticket.setPurchaseDate(Instant.now());
        ticket.setSeatNumber(request.getSeatNumber());
        ticket.setTravelClass(request.getTravelClass());
        ticket.setStatus("booked");

        try {
            return ticketRepository.save(ticket);
        } catch (DuplicateKeyException exception) {
            throw new ConflictException("This seat or passenger is already assigned to the flight", exception);
        }
    }

    @Transactional(readOnly = true)
    public TicketResponse getTicketById(UUID id) {
        return TicketResponse.from(findTicket(id));
    }

    /** Sets the ticket status to cancelled. The seat becomes available again (see migration V4). */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public TicketResponse cancelTicket(UUID id) {
        Ticket ticket = findTicket(id);
        // Same lock order as createTicket: flight first, then ticket.
        Flight flight = flightRepository.findByIdForUpdate(ticket.getFlight().getFlightId())
                .orElseThrow(() -> notFound(id));
        if (!ticketRepository.lockById(id)) {
            throw notFound(id);
        }
        ticket = findTicket(id);
        if ("cancelled".equals(ticket.getStatus())) {
            throw new ConflictException("The ticket is already cancelled");
        }
        if (NO_CANCEL_FLIGHT_STATUSES.contains(flight.getStatus())) {
            throw new ConflictException("The ticket cannot be cancelled when the flight status is " + flight.getStatus());
        }
        ticketRepository.updateStatus(id, "cancelled");
        return TicketResponse.from(findTicket(id));
    }

    private Ticket findTicket(UUID id) {
        return ticketRepository.findById(id).orElseThrow(() -> notFound(id));
    }

    private static ResourceNotFoundException notFound(UUID id) {
        return new ResourceNotFoundException("Ticket not found: " + id);
    }
}
