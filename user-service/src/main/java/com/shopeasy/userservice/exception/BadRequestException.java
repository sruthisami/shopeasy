package com.shopeasy.userservice.exception;

// A rule was broken by the input (e.g. wrong current password) -> 400
public class BadRequestException extends RuntimeException {
    public BadRequestException(String message) { super(message); }
}
