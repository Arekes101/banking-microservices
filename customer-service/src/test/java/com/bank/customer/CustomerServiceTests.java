package com.bank.customer;

import com.bank.customer.dto.CustomerRequest;
import com.bank.customer.dto.CustomerResponse;
import com.bank.customer.exception.DuplicateResourceException;
import com.bank.customer.exception.ResourceNotFoundException;
import com.bank.customer.service.CustomerService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CustomerServiceTests {

    @Autowired
    CustomerService service;
    @Autowired
    MockMvc mvc;

    @Test
    void createsAndReadsACustomer() {
        CustomerResponse created = service.createCustomer(request("asha@example.com", "9000000001"));
        assertThat(service.getCustomerById(created.customerId()).email()).isEqualTo("asha@example.com");
    }

    @Test
    void refusesAnEmailOrPhoneThatIsTaken() {
        service.createCustomer(request("asha@example.com", "9000000001"));
        assertThatThrownBy(() -> service.createCustomer(request("asha@example.com", "9000000002")))
                .isInstanceOf(DuplicateResourceException.class);
        assertThatThrownBy(() -> service.createCustomer(request("ravi@example.com", "9000000001")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void updateKeepsOwnEmailButNotSomeoneElses() {
        Long id = service.createCustomer(request("asha@example.com", "9000000001")).customerId();
        service.createCustomer(request("ravi@example.com", "9000000002"));

        assertThat(service.updateCustomer(id, request("asha@example.com", "9000000003")).phone()).isEqualTo("9000000003");
        assertThatThrownBy(() -> service.updateCustomer(id, request("ravi@example.com", "9000000003")))
                .isInstanceOf(DuplicateResourceException.class);
    }

    @Test
    void deletedCustomersAreGone() {
        Long id = service.createCustomer(request("asha@example.com", "9000000001")).customerId();
        service.deleteCustomer(id);
        assertThatThrownBy(() -> service.getCustomerById(id)).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void answersWithTheRightStatusCodes() throws Exception {
        mvc.perform(get("/api/v1/customers/999")).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/customers").contentType(MediaType.APPLICATION_JSON)
                .content("{\"firstName\": \"Asha\"}")).andExpect(status().isBadRequest());
    }

    private CustomerRequest request(String email, String phone) {
        return new CustomerRequest("Asha", "Nair", email, phone, "Kochi");
    }
}
