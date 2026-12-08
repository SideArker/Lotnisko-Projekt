package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.Baggage;
import java.math.BigDecimal;
import java.util.UUID;

public record BaggageResponse(Integer baggageId, UUID ticketId, String tagNumber, BigDecimal weightKg, String baggageType, String status) {
    public static BaggageResponse from(Baggage baggage) {
        return new BaggageResponse(baggage.getBaggageId(), baggage.getTicket().getTicketId(), baggage.getTagNumber(), baggage.getWeightKg(), baggage.getBaggageType(), baggage.getStatus());
    }
}
