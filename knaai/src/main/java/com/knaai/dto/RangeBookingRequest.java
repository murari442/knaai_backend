package com.knaai.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.UUID;

public record RangeBookingRequest(
    @NotNull UUID userId,
    @NotNull UUID salonId,
    @NotEmpty List<UUID> slotIds
) {}
