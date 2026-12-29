package com.shopeasy.userservice.dto;

/** One place for the field rules shared by several DTOs (the React app uses the same rules). */
public final class FieldRules {
    private FieldRules() { }

    /** Letters; space . ' - allowed inside the name (e.g. "D'Souza", "Mary-Ann"). */
    public static final String NAME = "^[A-Za-z][A-Za-z .'-]*$";
    public static final String NAME_MESSAGE = "can contain letters only";

    /** Indian mobile number: 10 digits, starts with 6, 7, 8 or 9. */
    public static final String PHONE = "^[6-9]\\d{9}$";
    public static final String PHONE_MESSAGE = "must be a 10-digit mobile number starting with 6-9";
}
