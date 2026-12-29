package com.shopeasy.userservice.exception;

// The user must wait before trying again (e.g. asking for a new code too often) -> 429
public class TooManyRequestsException extends RuntimeException {
    public TooManyRequestsException(String message) { super(message); }
}
