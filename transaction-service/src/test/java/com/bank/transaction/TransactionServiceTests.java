package com.bank.transaction;

import com.bank.transaction.client.AccountServiceClient;
import com.bank.transaction.client.MovementRejectedException;
import com.bank.transaction.dto.TransactionRequest;
import com.bank.transaction.dto.TransactionResponse;
import com.bank.transaction.enums.TransactionStatus;
import com.bank.transaction.enums.TransactionType;
import com.bank.transaction.exception.IdempotencyConflictException;
import com.bank.transaction.kafka.TransactionProducer;
import com.bank.transaction.service.TransactionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TransactionServiceTests {

    @Autowired
    TransactionService service;
    @Autowired
    JdbcTemplate jdbc;
    @Autowired
    MockMvc mvc;
    @MockitoBean
    AccountServiceClient accounts;
    @MockitoBean
    TransactionProducer producer;

    @Test
    void recordsASuccessfulTransferAndPublishesIt() {
        TransactionResponse response = service.createTransaction(transfer(1, 2, "10.00"), null);
        assertThat(response.status()).isEqualTo(TransactionStatus.SUCCESS);
        verify(producer).send(any());
    }

    @Test
    void recordsWhyATransferFailed() {
        doThrow(new MovementRejectedException("Insufficient balance")).when(accounts).move(any());
        TransactionResponse response = service.createTransaction(transfer(1, 2, "10.00"), null);
        assertThat(response.status()).isEqualTo(TransactionStatus.FAILED);
        assertThat(response.failureReason()).isEqualTo("Insufficient balance");
    }

    @Test
    void sameKeyIsPaidOnce() {
        String key = UUID.randomUUID().toString();
        TransactionResponse first = service.createTransaction(transfer(1, 2, "10.00"), key);
        TransactionResponse second = service.createTransaction(transfer(1, 2, "10.00"), key);
        assertThat(second.transactionId()).isEqualTo(first.transactionId());
        verify(accounts, times(1)).move(any());
        verify(producer, times(1)).send(any());
    }

    @Test
    void sameKeyWithOtherDetailsIsRefused() {
        String key = UUID.randomUUID().toString();
        service.createTransaction(transfer(1, 2, "10.00"), key);
        assertThatThrownBy(() -> service.createTransaction(transfer(1, 2, "99.00"), key))
                .isInstanceOf(IdempotencyConflictException.class);
    }

    @Test
    void anUnansweredTransferStaysPendingAndIsRetried() {
        doThrow(new ResourceAccessException("timed out")).when(accounts).move(any());
        TransactionResponse pending = service.createTransaction(transfer(1, 2, "10.00"), null);
        assertThat(pending.status()).isEqualTo(TransactionStatus.PENDING);
        verify(producer, never()).send(any());

        doNothing().when(accounts).move(any());
        jdbc.update("update transactions set transaction_time = dateadd('MINUTE', -5, transaction_time) "
                + "where transaction_id = ?", pending.transactionId());
        service.retryPending();
        assertThat(service.getTransactionById(pending.transactionId()).status()).isEqualTo(TransactionStatus.SUCCESS);
        verify(producer, times(1)).send(any());
    }

    @Test
    void listsAnAccountsTransactionsNewestFirst() {
        Long first = service.createTransaction(transfer(71, 72, "1.00"), null).transactionId();
        Long second = service.createTransaction(transfer(72, 71, "2.00"), null).transactionId();
        assertThat(service.getTransactionsByAccountId(71L)).extracting(TransactionResponse::transactionId)
                .containsExactly(second, first);
    }

    @Test
    void answersWithTheRightStatusCodes() throws Exception {
        send("{\"toAccountId\": 1, \"amount\": 5, \"transactionType\": \"DEPOSIT\"}", 201);
        send("{\"toAccountId\": 1, \"amount\": -5, \"transactionType\": \"DEPOSIT\"}", 400);
        send("{\"fromAccountId\": 1, \"toAccountId\": 1, \"amount\": 5, \"transactionType\": \"TRANSFER\"}", 400);
        doThrow(new MovementRejectedException("Insufficient balance")).when(accounts).move(any());
        send("{\"fromAccountId\": 1, \"amount\": 5, \"transactionType\": \"WITHDRAW\"}", 422);
    }

    private void send(String body, int expected) throws Exception {
        mvc.perform(post("/api/v1/transactions").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().is(expected));
    }

    private TransactionRequest transfer(long from, long to, String amount) {
        return new TransactionRequest(from, to, new BigDecimal(amount), TransactionType.TRANSFER);
    }
}
