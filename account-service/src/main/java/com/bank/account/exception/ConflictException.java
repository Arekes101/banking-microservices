package com.bank.account.exception;

/** The request is valid but the current state of the accounts does not allow it. */
public class ConflictException extends RuntimeException {
    public ConflictException(String message) {
        super(message);
    }
}
