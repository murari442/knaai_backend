package com.knaai.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record AppointmentRequest(
    @NotNull UUID salonId,
    @Positive int chairNumber,
    @NotNull OffsetDateTime startTime,
    @NotEmpty List<@NotNull UUID> serviceIds
) {}
