package com.supermarket.pos.exception;

import java.time.LocalDateTime;

/**
 * Standard error response structure for all API error responses.
 * Used by GlobalExceptionHandler to provide consistent error formatting.
 */
public record ErrorResponse(
    LocalDateTime timestamp,
    int status,
    String error,
    String message,
    String path
) {}
