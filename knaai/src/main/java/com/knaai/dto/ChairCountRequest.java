package com.knaai.dto;

import jakarta.validation.constraints.Min;

public record ChairCountRequest(@Min(1) int chairs) {}
