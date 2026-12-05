package com.knaai.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserRequest(
    @NotBlank String name,
    @Pattern(regexp = "\\d{10,15}") String phoneNumber,
    @Email @NotBlank String emailId,
    @Size(min = 8, max = 72) @NotBlank String password
) {}
