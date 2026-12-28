package com.bank.account.dto;

import com.bank.account.entity.Account;
import com.bank.account.enums.AccountStatus;
import com.bank.account.enums.AccountType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AccountResponse(Long accountId, Long customerId, String accountNumber, AccountType accountType,
                              BigDecimal balance, AccountStatus status, LocalDateTime createdAt) {

    public static AccountResponse from(Account account) {
        return new AccountResponse(account.getAccountId(), account.getCustomerId(), account.getAccountNumber(),
                account.getAccountType(), account.getBalance(), account.getStatus(), account.getCreatedAt());
    }
}
