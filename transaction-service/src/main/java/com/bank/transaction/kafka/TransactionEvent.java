package com.bank.transaction.kafka;

import com.bank.transaction.entity.Transaction;
import com.bank.transaction.enums.TransactionStatus;
import com.bank.transaction.enums.TransactionType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionEvent(Long transactionId, Long fromAccountId, Long toAccountId, BigDecimal amount,
                               TransactionType transactionType, TransactionStatus status,
                               LocalDateTime transactionTime) {

    public static TransactionEvent from(Transaction transaction) {
        return new TransactionEvent(transaction.getTransactionId(), transaction.getFromAccountId(),
                transaction.getToAccountId(), transaction.getAmount(), transaction.getTransactionType(),
                transaction.getStatus(), transaction.getTransactionTime());
    }
}
