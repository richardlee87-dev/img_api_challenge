package com.example.imgapi.exception;

/**
 * Wrapper exception for any failures when interacting with the external Imgur API.
 * This is used to translate low-level HTTP/client errors to meaningful API responses,
 * and to trigger Resilience4j circuit breakers/retries.
 */
public class ImgurException extends RuntimeException {
    public ImgurException(String message) { super(message); }
}
