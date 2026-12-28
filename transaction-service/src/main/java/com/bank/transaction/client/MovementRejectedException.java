package com.bank.transaction.client;

public class MovementRejectedException extends RuntimeException {
    public MovementRejectedException(String message) {
        super(message);
    }
}
