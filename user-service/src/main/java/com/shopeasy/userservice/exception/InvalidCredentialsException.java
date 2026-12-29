package com.shopeasy.userservice.exception;

// Wrong email OR password. One message for both, so attackers can't tell which emails exist.
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() { super("Invalid email or password"); }
}