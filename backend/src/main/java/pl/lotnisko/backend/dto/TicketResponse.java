package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.Ticket;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record TicketResponse(UUID ticketId, Integer passengerId, Integer flightId, String seatNumber,
                             String travelClass, BigDecimal price, Instant purchaseDate, String status) {
    public static TicketResponse from(Ticket ticket) {
        return new TicketResponse(ticket.getTicketId(), ticket.getPassenger().getPassengerId(),
                ticket.getFlight().getFlightId(), ticket.getSeatNumber(), ticket.getTravelClass(),
                ticket.getPrice(), ticket.getPurchaseDate(), ticket.getStatus());
    }
}
