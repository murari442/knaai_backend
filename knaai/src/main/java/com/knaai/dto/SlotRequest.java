package com.knaai.dto;

import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SlotRequest(
    @NotNull OffsetDateTime startTime,
    @NotNull OffsetDateTime endTime,
    @NotNull UUID serviceId
) {}
