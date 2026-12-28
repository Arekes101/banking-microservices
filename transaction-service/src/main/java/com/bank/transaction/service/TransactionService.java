package com.bank.transaction.service;

import com.bank.transaction.client.AccountServiceClient;
import com.bank.transaction.client.MovementRejectedException;
import com.bank.transaction.dto.TransactionRequest;
import com.bank.transaction.dto.TransactionResponse;
import com.bank.transaction.entity.Transaction;
import com.bank.transaction.enums.TransactionStatus;
import com.bank.transaction.exception.IdempotencyConflictException;
import com.bank.transaction.exception.ResourceNotFoundException;
import com.bank.transaction.kafka.TransactionEvent;
import com.bank.transaction.kafka.TransactionProducer;
import com.bank.transaction.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Records a transaction as PENDING first, then asks account-service to move the money, then stores the outcome.
 * If the answer never arrives, the transaction stays PENDING and is sent again with the same reference.
 */
@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);

    private final TransactionRepository transactionRepository;
    private final AccountServiceClient accountServiceClient;
    private final TransactionProducer transactionProducer;

    public TransactionService(TransactionRepository transactionRepository,
                              AccountServiceClient accountServiceClient,
                              TransactionProducer transactionProducer) {
        this.transactionRepository = transactionRepository;
        this.accountServiceClient = accountServiceClient;
        this.transactionProducer = transactionProducer;
    }

    /** @param idempotencyKey chosen by the caller, so that a retry does not pay twice; may be null */
    public TransactionResponse createTransaction(TransactionRequest request, String idempotencyKey) {
        String reference = idempotencyKey == null ? UUID.randomUUID().toString() : idempotencyKey;
        Transaction transaction = transactionRepository.findByReference(reference)
                .orElseGet(() -> savePending(request, reference));
        if (!matches(transaction, request)) {
            throw new IdempotencyConflictException("This Idempotency-Key was already used for a different transaction");
        }
        return TransactionResponse.from(settle(transaction));
    }

    public TransactionResponse getTransactionById(Long id) {
        return transactionRepository.findById(id).map(TransactionResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("Transaction not found"));
    }

    public List<TransactionResponse> getAllTransactions() {
        return transactionRepository.findAll().stream().map(TransactionResponse::from).toList();
    }

    public List<TransactionResponse> getTransactionsByAccountId(Long accountId) {
        return transactionRepository.findByAccount(accountId).stream().map(TransactionResponse::from).toList();
    }

    @Scheduled(fixedDelayString = "${transactions.retry-interval}")
    public void retryPending() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(30);
        transactionRepository
                .findTop50ByStatusAndTransactionTimeBeforeOrderByTransactionId(TransactionStatus.PENDING, before)
                .forEach(this::settle);
    }

    private Transaction savePending(TransactionRequest request, String reference) {
        try {
            return transactionRepository.saveAndFlush(Transaction.builder()
                    .reference(reference)
                    .fromAccountId(request.fromAccountId())
                    .toAccountId(request.toAccountId())
                    .amount(request.amount())
                    .transactionType(request.transactionType())
                    .status(TransactionStatus.PENDING)
                    .build());
        } catch (DataIntegrityViolationException ex) {
            // The same request arrived twice at once and the other copy was saved first.
            return transactionRepository.findByReference(reference).orElseThrow(() -> ex);
        }
    }

    private Transaction settle(Transaction transaction) {
        if (transaction.getStatus() != TransactionStatus.PENDING) {
            return transaction;
        }
        TransactionStatus status = TransactionStatus.SUCCESS;
        String reason = null;
        try {
            accountServiceClient.move(transaction);
        } catch (MovementRejectedException ex) {
            status = TransactionStatus.FAILED;
            reason = ex.getMessage();
        } catch (RestClientException ex) {
            log.warn("Transaction {} is still pending: {}", transaction.getTransactionId(), ex.getMessage());
            return transaction;
        }

        boolean finishedHere = transactionRepository.finish(transaction.getTransactionId(), status, reason) == 1;
        Transaction finished = transactionRepository.findById(transaction.getTransactionId()).orElseThrow();
        if (finishedHere) {
            transactionProducer.send(TransactionEvent.from(finished));
        }
        return finished;
    }

    private boolean matches(Transaction transaction, TransactionRequest request) {
        return transaction.getTransactionType() == request.transactionType()
                && transaction.getAmount().compareTo(request.amount()) == 0
                && Objects.equals(transaction.getFromAccountId(), request.fromAccountId())
                && Objects.equals(transaction.getToAccountId(), request.toAccountId());
    }
}
