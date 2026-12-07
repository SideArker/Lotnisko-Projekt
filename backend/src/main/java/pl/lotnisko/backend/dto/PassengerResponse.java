package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.Passenger;

public record PassengerResponse(Integer passengerId, String firstName, String lastName, String countryCode) {
    public static PassengerResponse from(Passenger passenger) {
        return new PassengerResponse(passenger.getPassengerId(), passenger.getFirstName(), passenger.getLastName(),
                passenger.getCitizenshipCountry().getCountryCode());
    }
}
