package com.bank.transaction.dto;

import com.bank.transaction.enums.TransactionType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record TransactionRequest(
        Long fromAccountId,
        Long toAccountId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull TransactionType transactionType) {

    @AssertTrue(message = "DEPOSIT needs only toAccountId, WITHDRAW only fromAccountId, and TRANSFER two different accounts")
    public boolean isAccountsValid() {
        if (transactionType == null) {
            return true;
        }
        return switch (transactionType) {
            case DEPOSIT -> fromAccountId == null && toAccountId != null;
            case WITHDRAW -> fromAccountId != null && toAccountId == null;
            case TRANSFER -> fromAccountId != null && toAccountId != null && !fromAccountId.equals(toAccountId);
        };
    }
}
