package com.bank.notification;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TransactionEvent(Long transactionId, Long fromAccountId, Long toAccountId, BigDecimal amount,
                               String transactionType, String status, LocalDateTime transactionTime) {
}
