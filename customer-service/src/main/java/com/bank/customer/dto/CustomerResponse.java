package com.bank.customer.dto;

import com.bank.customer.entity.Customer;
import com.bank.customer.enums.CustomerStatus;

import java.time.LocalDateTime;

public record CustomerResponse(Long customerId, String firstName, String lastName, String email, String phone,
                               String address, CustomerStatus status, LocalDateTime createdAt) {

    public static CustomerResponse from(Customer customer) {
        return new CustomerResponse(customer.getCustomerId(), customer.getFirstName(), customer.getLastName(),
                customer.getEmail(), customer.getPhone(), customer.getAddress(), customer.getStatus(),
                customer.getCreatedAt());
    }
}
