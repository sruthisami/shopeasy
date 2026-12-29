package com.shopeasy.userservice.exception;

import java.time.LocalDateTime;
import java.util.Map;

// Every error response looks the same, so the frontend handles errors in one place
public record ApiError(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path,
        Map<String, String> fieldErrors) {
}