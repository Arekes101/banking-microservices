package com.bank.transaction.dto;

import com.bank.transaction.entity.Transaction;
import com.bank.transaction.enums.TransactionStatus;
import com.bank.transaction.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionResponse(Long transactionId, Long fromAccountId, Long toAccountId, BigDecimal amount,
                                  TransactionType transactionType, TransactionStatus status, String failureReason,
                                  LocalDateTime transactionTime) {

    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(transaction.getTransactionId(), transaction.getFromAccountId(),
                transaction.getToAccountId(), transaction.getAmount(), transaction.getTransactionType(),
                transaction.getStatus(), transaction.getFailureReason(), transaction.getTransactionTime());
    }
}
