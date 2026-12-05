package com.knaai.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.List;

public record AvailabilityRequest(
    @NotNull LocalDate date,
    @NotEmpty List<@NotNull @jakarta.validation.Valid ChairHoursRequest> chairs
) {}
