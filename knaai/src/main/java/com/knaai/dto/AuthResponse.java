package com.knaai.dto;

import java.util.UUID;

public record AuthResponse(String token, String role, UUID accountId) {}
