package com.bank.account;

import com.bank.account.dto.MovementRequest;
import com.bank.account.entity.Account;
import com.bank.account.enums.AccountStatus;
import com.bank.account.enums.AccountType;
import com.bank.account.exception.ConflictException;
import com.bank.account.exception.ResourceNotFoundException;
import com.bank.account.repository.AccountRepository;
import com.bank.account.service.AccountService;
import com.bank.account.service.MovementService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
class MovementServiceTests {

    @Autowired
    MovementService movements;
    @Autowired
    AccountService accountService;
    @Autowired
    AccountRepository accounts;

    @Test
    void movesMoneyBetweenAccounts() {
        Long from = account("100.00");
        Long to = account("5.00");
        movements.move(request(from, to, "40.50"));
        assertBalance(from, "59.50");
        assertBalance(to, "45.50");
    }

    @Test
    void depositsAndWithdraws() {
        Long id = account("10.00");
        movements.move(request(null, id, "5.00"));
        assertBalance(id, "15.00");
        movements.move(request(id, null, "15.00"));
        assertBalance(id, "0.00");
    }

    @Test
    void changesNothingWhenTheMovementCannotFinish() {
        Long from = account("100.00");
        Long closed = account("0.00");
        accountService.closeAccount(closed);

        assertThatThrownBy(() -> movements.move(request(from, account("0.00"), "100.01"))).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> movements.move(request(from, closed, "10.00"))).isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> movements.move(request(from, 999_999L, "10.00"))).isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> movements.move(request(from, from, "10.00"))).isInstanceOf(ConflictException.class);
        assertBalance(from, "100.00");
    }

    @Test
    void repeatingAReferenceMovesMoneyOnce() throws Exception {
        Long from = account("100.00");
        Long to = account("0.00");
        MovementRequest request = request(from, to, "10.00");
        inParallel(20, i -> request);
        assertBalance(from, "90.00");
        assertBalance(to, "10.00");
    }

    @Test
    void parallelWithdrawalsNeverOverdraw() throws Exception {
        Long id = account("100.00");
        int succeeded = inParallel(50, i -> request(id, null, "10.00"));
        assertThat(succeeded).isEqualTo(10);
        assertBalance(id, "0.00");
    }

    @Test
    void oppositeTransfersDoNotDeadlock() throws Exception {
        Long a = account("1000.00");
        Long b = account("1000.00");
        int succeeded = inParallel(60, i -> i % 2 == 0 ? request(a, b, "10.00") : request(b, a, "10.00"));
        assertThat(succeeded).isEqualTo(60);
        assertBalance(a, "1000.00");
        assertBalance(b, "1000.00");
    }

    @Test
    void onlyEmptyAccountsCanBeClosed() {
        Long id = account("1.00");
        assertThatThrownBy(() -> accountService.closeAccount(id)).isInstanceOf(ConflictException.class);
        movements.move(request(id, null, "1.00"));
        accountService.closeAccount(id);
        assertThat(accountService.getAccountById(id).status()).isEqualTo(AccountStatus.CLOSED);
    }

    private interface RequestFactory {
        MovementRequest create(int index);
    }

    /** Runs the movements on 16 threads and returns how many were accepted. */
    private int inParallel(int count, RequestFactory factory) throws Exception {
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            MovementRequest request = factory.create(i);
            tasks.add(() -> {
                try {
                    movements.move(request);
                    return true;
                } catch (ConflictException ex) {
                    return false;
                }
            });
        }
        int accepted = 0;
        try (ExecutorService pool = Executors.newFixedThreadPool(16)) {
            for (Future<Boolean> result : pool.invokeAll(tasks)) {
                accepted += result.get() ? 1 : 0;
            }
        }
        return accepted;
    }

    private Long account(String balance) {
        return accounts.save(Account.builder().customerId(1L).accountType(AccountType.SAVINGS)
                .accountNumber(UUID.randomUUID().toString()).balance(new BigDecimal(balance)).build()).getAccountId();
    }

    private MovementRequest request(Long from, Long to, String amount) {
        return new MovementRequest(UUID.randomUUID().toString(), from, to, new BigDecimal(amount));
    }

    private void assertBalance(Long id, String expected) {
        assertThat(accountService.getAccountById(id).balance()).isEqualByComparingTo(expected);
    }
}
