package com.knaai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record WalkInBookingRequest(
    @NotBlank String customerName,
    @Pattern(regexp = "[0-9+() -]{7,15}") String customerPhone
) {}
