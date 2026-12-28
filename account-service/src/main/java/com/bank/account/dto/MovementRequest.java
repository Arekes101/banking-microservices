package com.bank.account.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Money leaving one account, entering another, or both. A deposit has no source and a withdrawal has no target.
 */
public record MovementRequest(
        @NotBlank String reference,
        Long fromAccountId,
        Long toAccountId,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount) {
}
