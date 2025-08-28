package com.example.imgapi.exception;

/**
 * Thrown when an input precondition fails validation or business rules.
 */
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
