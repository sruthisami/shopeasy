package com.shopeasy.userservice.exception;

// Thrown when a user is missing or soft-deleted. Becomes HTTP 404 later.
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) { super(message); }
}