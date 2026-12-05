package com.knaai.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.OffsetDateTime;

public record ChairHoursRequest(
    @Positive int chairNumber,
    @NotNull OffsetDateTime workingHourStart,
    @NotNull OffsetDateTime workingHourEnd
) {}
