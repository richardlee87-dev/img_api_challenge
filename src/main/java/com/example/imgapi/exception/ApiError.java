package com.example.imgapi.exception;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.Instant;

/**
 * Standardized error payload returned by the global exception handler.
 */
@Data @AllArgsConstructor
public class ApiError {
    private Instant timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
}
