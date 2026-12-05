package com.knaai.dto;

import java.time.OffsetDateTime;

public record ApiError(OffsetDateTime timestamp, int status, String error, String message) {
    public ApiError(int status, String error, String message) {
        this(OffsetDateTime.now(), status, error, message);
    }
}
