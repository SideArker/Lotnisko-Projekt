package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.Aircraft;

public record AircraftResponse(Integer aircraftId, Integer airlineId, String model, String registration, Integer seats) {
    public static AircraftResponse from(Aircraft aircraft) {
        return new AircraftResponse(aircraft.getAircraftId(), aircraft.getAirline().getAirlineId(),
                aircraft.getModel(), aircraft.getRegistration(), aircraft.getSeats());
    }
}
