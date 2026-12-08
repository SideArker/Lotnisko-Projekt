package pl.lotnisko.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Positive value adds points, negative value redeems them. The balance cannot go below 0. */
public record AddLoyaltyPointsRequest(@NotNull @Min(-1_000_000) @Max(1_000_000) Integer points) {}
