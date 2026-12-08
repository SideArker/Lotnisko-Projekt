package pl.lotnisko.backend.dto;

import pl.lotnisko.backend.model.Flight;
import java.time.Instant;

public record FlightResponse(
        Integer flightId, String flightNumber,
        Integer aircraftId, String aircraftModel,
        Integer airlineId, String airlineName, String airlineIataCode,
        Integer originAirportId, String originIataCode, String originCity,
        Integer destinationAirportId, String destinationIataCode, String destinationCity,
        Instant departureTime, Instant arrivalTime, Instant actualDepartureTime,
        Instant actualArrivalTime, String status, Integer gateId, String gateName,
        Integer terminalId, String terminalName
) {
    public static FlightResponse from(Flight flight) {
        var aircraft = flight.getAircraft();
        var airline = aircraft.getAirline();
        var origin = flight.getOriginAirport();
        var destination = flight.getDestinationAirport();
        var gate = flight.getGate();
        var terminal = gate == null ? null : gate.getTerminal();
        return new FlightResponse(flight.getFlightId(), flight.getFlightNumber(),
                aircraft.getAircraftId(), aircraft.getModel(),
                airline.getAirlineId(), airline.getName(), airline.getIataCode(),
                origin.getAirportId(), origin.getIataCode(), origin.getCity(),
                destination.getAirportId(), destination.getIataCode(), destination.getCity(),
                flight.getDepartureTime(), flight.getArrivalTime(), flight.getActualDepartureTime(),
                flight.getActualArrivalTime(), flight.getStatus(),
                gate == null ? null : gate.getGateId(), gate == null ? null : gate.getName(),
                terminal == null ? null : terminal.getTerminalId(), terminal == null ? null : terminal.getName());
    }
}
