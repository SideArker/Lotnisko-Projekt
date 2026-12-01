package pl.lotnisko.backend.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import pl.lotnisko.backend.dto.CreateTicketRequest;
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

@Service
public class TicketService {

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

    public List<Ticket> findAll() {
        return ticketRepository.findAll();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Ticket createTicket(CreateTicketRequest request) {
        if (request.getTravelClass() == null
                || !List.of(
                "economy", "premium_economy", "business", "first"
        ).contains(request.getTravelClass())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Niepoprawna klasa podrozy"
            );
        }

        Flight lot = flightRepository
                .findByIdForUpdate(request.getFlightId())
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Flight not found"
                        )
                );

        Passenger pasazer = passengerRepository
                .findById(request.getPassengerId())
                .orElseThrow(
                        () -> new ResourceNotFoundException(
                                "Passenger not found"
                        )
                );

        if ("cancelled".equals(lot.getStatus())) {
            throw new ConflictException(
                    "Nie mozna sprzedac biletu na anulowany lot"
            );
        }

        if (ticketRepository.existsByFlight_FlightIdAndSeatNumber(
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
                    "Pasazer ma juz bilet na ten lot"
            );
        }

        if (ticketRepository.countActiveByFlight(
                request.getFlightId()
        ) >= lot.getAircraft().getSeats()) {
            throw new ConflictException(
                    "Brak wolnych miejsc w samolocie"
            );
        }

        Ticket bilet = new Ticket();
        bilet.setPassenger(pasazer);
        bilet.setFlight(lot);
        bilet.setPrice(BigDecimal.ZERO);
        bilet.setPurchaseDate(Instant.now());
        bilet.setSeatNumber(request.getSeatNumber());
        bilet.setTravelClass(request.getTravelClass());
        bilet.setStatus("booked");

        return ticketRepository.save(bilet);
    }
}