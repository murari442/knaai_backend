package com.knaai.dto;

import java.time.OffsetDateTime;
import java.util.List;

public record ChairAvailability(
    int chairNumber,
    OffsetDateTime workingHourStart,
    OffsetDateTime workingHourEnd,
    List<BusyInterval> bookings
) {
    public record BusyInterval(OffsetDateTime startTime, OffsetDateTime endTime) {}
}
