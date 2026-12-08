package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.LoyaltyProgram;


public record LoyaltyProgramResponse(Integer loyaltyId, Integer passengerId, Integer points, String cardNumber) {
    public static LoyaltyProgramResponse from(LoyaltyProgram card) {
        return new LoyaltyProgramResponse(card.getLoyaltyId(), card.getPassenger().getPassengerId(), card.getPoints(), card.getCardNumber());
    }
}
