package com.example.imgapi.exception;

/**
 * Thrown when a user attempts an operation they are not authorized to perform.
 */
public class ForbiddenException extends RuntimeException {
    public ForbiddenException(String message) { super(message); }
}
