package com.bank.account.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A completed movement of money. The reference is the primary key, so the same movement cannot happen twice. */
@Entity
@Table(name = "movements")
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class Movement {

    @Id
    private String reference;

    private Long fromAccountId;

    private Long toAccountId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private LocalDateTime createdAt;
}
