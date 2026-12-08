package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.Positive;

/** gateId = null removes the gate from the flight. */
public record UpdateFlightGateRequest(@Positive Integer gateId) {}
