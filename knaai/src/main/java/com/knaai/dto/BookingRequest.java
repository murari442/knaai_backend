package com.knaai.dto;

import jakarta.validation.constraints.NotNull;
import java.util.UUID;

public record BookingRequest(
    @NotNull UUID userId,
    @NotNull UUID salonId,
    @NotNull UUID slotId
) {}
