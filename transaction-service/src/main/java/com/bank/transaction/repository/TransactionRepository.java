package com.bank.transaction.repository;

import com.bank.transaction.entity.Transaction;
import com.bank.transaction.enums.TransactionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    Optional<Transaction> findByReference(String reference);

    @Query("select t from Transaction t where t.fromAccountId = :accountId or t.toAccountId = :accountId "
            + "order by t.transactionId desc")
    List<Transaction> findByAccount(Long accountId);

    List<Transaction> findTop50ByStatusAndTransactionTimeBeforeOrderByTransactionId(
            TransactionStatus status, LocalDateTime before);

    /** Finishes a pending transaction. Returns 0 if another request already finished it. */
    @Modifying
    @Transactional
    @Query("update Transaction t set t.status = :status, t.failureReason = :reason "
            + "where t.transactionId = :id and t.status = com.bank.transaction.enums.TransactionStatus.PENDING")
    int finish(Long id, TransactionStatus status, String reason);
}
