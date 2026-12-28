package com.bank.transaction.client;

import com.bank.transaction.entity.Transaction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ProblemDetail;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.time.Duration;

@Component
public class AccountServiceClient {

    private record Movement(String reference, Long fromAccountId, Long toAccountId, BigDecimal amount) {
    }

    private final RestClient client;

    public AccountServiceClient(@Value("${account-service.url}") String url) {
        SimpleClientHttpRequestFactory http = new SimpleClientHttpRequestFactory();
        http.setConnectTimeout(Duration.ofSeconds(2));
        http.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder().baseUrl(url).requestFactory(http).build();
    }

    /**
     * Asks account-service to move the money. It is safe to repeat, because the reference is only used once there.
     *
     * @throws MovementRejectedException if the accounts do not allow it, for example because of a low balance
     */
    public void move(Transaction transaction) {
        try {
            client.post().uri("/internal/movements")
                    .body(new Movement(transaction.getReference(), transaction.getFromAccountId(),
                            transaction.getToAccountId(), transaction.getAmount()))
                    .retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound | HttpClientErrorException.Conflict ex) {
            ProblemDetail problem = ex.getResponseBodyAs(ProblemDetail.class);
            throw new MovementRejectedException(problem == null ? "Rejected" : problem.getDetail());
        }
    }
}
