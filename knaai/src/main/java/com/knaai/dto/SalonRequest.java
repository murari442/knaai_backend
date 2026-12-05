package com.knaai.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

public record SalonRequest(
    @NotBlank String name,
    @Pattern(regexp = "\\d{10}") String phoneNumber,
    @Email @NotBlank String emailId,
    @NotBlank String address,
    BigDecimal latitude,
    BigDecimal longitude,
    @Min(1) int chairs,
    @Size(min = 8, max = 72) @NotBlank String password
) {}
