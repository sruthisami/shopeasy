package com.shopeasy.userservice.exception;

// Refresh token is unknown, expired or already used -> 401
public class InvalidTokenException extends RuntimeException {
    public InvalidTokenException(String message) { super(message); }
}
