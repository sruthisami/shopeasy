package com.shopeasy.userservice.exception;

// Thrown when an email or phone already exists. Becomes HTTP 409 later.
public class DuplicateResourceException extends RuntimeException {
    public DuplicateResourceException(String message) { super(message); }
}