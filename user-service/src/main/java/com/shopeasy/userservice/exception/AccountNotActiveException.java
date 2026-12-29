package com.shopeasy.userservice.exception;

// Correct password, but the account is LOCKED or INACTIVE -> 403
public class AccountNotActiveException extends RuntimeException {
    public AccountNotActiveException(String message) { super(message); }
}