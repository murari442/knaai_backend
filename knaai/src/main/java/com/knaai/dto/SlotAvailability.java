package com.knaai.dto;

import com.knaai.entity.Service;
import java.time.OffsetDateTime;
import java.util.UUID;

public record SlotAvailability(
    UUID id,
    OffsetDateTime startTime,
    OffsetDateTime endTime,
    Service service,
    boolean booked
) {}
