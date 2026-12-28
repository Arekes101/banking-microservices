package com.bank.account.client;

import com.bank.account.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Component
public class CustomerServiceClient {

    private final RestClient client;

    public CustomerServiceClient(@Value("${customer-service.url}") String url) {
        SimpleClientHttpRequestFactory http = new SimpleClientHttpRequestFactory();
        http.setConnectTimeout(Duration.ofSeconds(2));
        http.setReadTimeout(Duration.ofSeconds(5));
        this.client = RestClient.builder().baseUrl(url).requestFactory(http).build();
    }

    public void requireCustomer(Long customerId) {
        try {
            client.get().uri("/api/v1/customers/{id}", customerId).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound ex) {
            throw new ResourceNotFoundException("Customer with ID " + customerId + " not found");
        }
    }
}
