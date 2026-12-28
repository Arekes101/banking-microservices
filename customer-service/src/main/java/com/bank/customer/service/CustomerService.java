package com.bank.customer.service;

import com.bank.customer.dto.CustomerRequest;
import com.bank.customer.dto.CustomerResponse;
import com.bank.customer.entity.Customer;
import com.bank.customer.exception.DuplicateResourceException;
import com.bank.customer.exception.ResourceNotFoundException;
import com.bank.customer.repository.CustomerRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class CustomerService {

    private final CustomerRepository customerRepository;

    public CustomerService(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    public CustomerResponse createCustomer(CustomerRequest request) {
        return save(new Customer(), request);
    }

    public CustomerResponse getCustomerById(Long id) {
        return CustomerResponse.from(find(id));
    }

    public List<CustomerResponse> getAllCustomers() {
        return customerRepository.findAll().stream().map(CustomerResponse::from).toList();
    }

    public CustomerResponse updateCustomer(Long id, CustomerRequest request) {
        return save(find(id), request);
    }

    public void deleteCustomer(Long id) {
        customerRepository.delete(find(id));
    }

    private CustomerResponse save(Customer customer, CustomerRequest request) {
        refuseIfTaken(customerRepository.findByEmail(request.email()), customer, "Email already exists");
        refuseIfTaken(customerRepository.findByPhone(request.phone()), customer, "Phone number already exists");
        customer.setFirstName(request.firstName());
        customer.setLastName(request.lastName());
        customer.setEmail(request.email());
        customer.setPhone(request.phone());
        customer.setAddress(request.address());
        return CustomerResponse.from(customerRepository.save(customer));
    }

    /** A customer may keep their own email and phone when updating. */
    private void refuseIfTaken(Optional<Customer> owner, Customer customer, String message) {
        if (owner.isPresent() && !owner.get().getCustomerId().equals(customer.getCustomerId())) {
            throw new DuplicateResourceException(message);
        }
    }

    private Customer find(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found"));
    }
}
