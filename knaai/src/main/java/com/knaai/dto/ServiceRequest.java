package com.knaai.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record ServiceRequest(
    @NotBlank String name,
    @NotNull @DecimalMin("0.01") BigDecimal price,
    @jakarta.validation.constraints.Min(1) @jakarta.validation.constraints.Max(1440) int durationMinutes
) {
    public ServiceRequest(String name, BigDecimal price) {
        this(name, price, 30);
    }
}
