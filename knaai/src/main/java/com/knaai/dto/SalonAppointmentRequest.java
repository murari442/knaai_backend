package com.knaai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record SalonAppointmentRequest(
    @NotNull UUID salonId,
    @Positive int chairNumber,
    @NotNull OffsetDateTime startTime,
    @NotEmpty List<@NotNull UUID> serviceIds,
    @NotBlank String customerName,
    @Pattern(regexp = "[0-9+() -]{7,15}") String customerPhone
) {
    public AppointmentRequest appointment() {
        return new AppointmentRequest(salonId, chairNumber, startTime, serviceIds);
    }

    public WalkInBookingRequest walkIn() {
        return new WalkInBookingRequest(customerName, customerPhone);
    }
}
