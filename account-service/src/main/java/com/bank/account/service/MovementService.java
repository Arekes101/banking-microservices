package com.bank.account.service;

import com.bank.account.dto.MovementRequest;
import com.bank.account.entity.Account;
import com.bank.account.entity.Movement;
import com.bank.account.enums.AccountStatus;
import com.bank.account.exception.ConflictException;
import com.bank.account.exception.ResourceNotFoundException;
import com.bank.account.repository.AccountRepository;
import com.bank.account.repository.MovementRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

@Service
public class MovementService {

    private final AccountRepository accountRepository;
    private final MovementRepository movementRepository;

    public MovementService(AccountRepository accountRepository, MovementRepository movementRepository) {
        this.accountRepository = accountRepository;
        this.movementRepository = movementRepository;
    }

    /**
     * Changes both balances in one database transaction, so either both change or neither does.
     * Sending the same reference again has no further effect.
     */
    @Transactional
    public void move(MovementRequest request) {
        if (Objects.equals(request.fromAccountId(), request.toAccountId())) {
            throw new ConflictException("The two accounts must be different");
        }
        Map<Long, Account> accounts = lock(request);
        if (movementRepository.existsById(request.reference())) {
            return;
        }

        Account from = accounts.get(request.fromAccountId());
        if (from != null) {
            if (from.getBalance().compareTo(request.amount()) < 0) {
                throw new ConflictException("Insufficient balance");
            }
            from.setBalance(from.getBalance().subtract(request.amount()));
        }
        Account to = accounts.get(request.toAccountId());
        if (to != null) {
            to.setBalance(to.getBalance().add(request.amount()));
        }
        movementRepository.save(new Movement(request.reference(), request.fromAccountId(), request.toAccountId(),
                request.amount(), LocalDateTime.now()));
    }

    /** Locks accounts in ID order. Two opposite transfers then queue up instead of blocking each other for ever. */
    private Map<Long, Account> lock(MovementRequest request) {
        Map<Long, Account> accounts = new HashMap<>();
        Stream.of(request.fromAccountId(), request.toAccountId())
                .filter(Objects::nonNull)
                .sorted()
                .forEach(id -> {
                    Account account = accountRepository.findAndLock(id)
                            .orElseThrow(() -> new ResourceNotFoundException("Account " + id + " not found"));
                    if (account.getStatus() != AccountStatus.ACTIVE) {
                        throw new ConflictException("Account " + id + " is not active");
                    }
                    accounts.put(id, account);
                });
        return accounts;
    }
}
