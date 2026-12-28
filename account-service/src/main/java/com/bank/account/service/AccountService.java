package com.bank.account.service;

import com.bank.account.client.CustomerServiceClient;
import com.bank.account.dto.AccountResponse;
import com.bank.account.dto.CreateAccountRequest;
import com.bank.account.entity.Account;
import com.bank.account.enums.AccountStatus;
import com.bank.account.exception.ConflictException;
import com.bank.account.exception.ResourceNotFoundException;
import com.bank.account.repository.AccountRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
public class AccountService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final AccountRepository accountRepository;
    private final CustomerServiceClient customerServiceClient;

    public AccountService(AccountRepository accountRepository, CustomerServiceClient customerServiceClient) {
        this.accountRepository = accountRepository;
        this.customerServiceClient = customerServiceClient;
    }

    public AccountResponse createAccount(CreateAccountRequest request) {
        customerServiceClient.requireCustomer(request.customerId());
        if (accountRepository.existsByCustomerIdAndAccountTypeAndStatusNot(
                request.customerId(), request.accountType(), AccountStatus.CLOSED)) {
            throw new ConflictException("Customer already has this account type");
        }
        Account account = Account.builder()
                .customerId(request.customerId())
                .accountType(request.accountType())
                .balance(request.balance())
                .accountNumber("%012d".formatted(RANDOM.nextLong(1_000_000_000_000L)))
                .build();
        return AccountResponse.from(accountRepository.save(account));
    }

    public AccountResponse getAccountById(Long id) {
        return accountRepository.findById(id).map(AccountResponse::from).orElseThrow(() -> notFound(id));
    }

    public List<AccountResponse> getAllAccounts() {
        return accountRepository.findAll().stream().map(AccountResponse::from).toList();
    }

    public List<AccountResponse> getAccountsByCustomerId(Long customerId) {
        return accountRepository.findByCustomerId(customerId).stream().map(AccountResponse::from).toList();
    }

    /** Accounts are closed rather than deleted, so their history stays meaningful. */
    @Transactional
    public void closeAccount(Long id) {
        Account account = accountRepository.findAndLock(id).orElseThrow(() -> notFound(id));
        if (account.getBalance().signum() != 0) {
            throw new ConflictException("Only an empty account can be closed");
        }
        account.setStatus(AccountStatus.CLOSED);
    }

    private ResourceNotFoundException notFound(Long id) {
        return new ResourceNotFoundException("Account " + id + " not found");
    }
}
