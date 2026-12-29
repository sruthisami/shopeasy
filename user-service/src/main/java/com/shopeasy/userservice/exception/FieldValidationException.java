package com.shopeasy.userservice.exception;

import java.util.Map;

// Business-rule check on several fields failed (e.g. "dress size is not available for MALE") -> 400 + fieldErrors
public class FieldValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    public FieldValidationException(Map<String, String> fieldErrors) {
        super("Validation failed");
        this.fieldErrors = fieldErrors;
    }

    public Map<String, String> getFieldErrors() { return fieldErrors; }
}
