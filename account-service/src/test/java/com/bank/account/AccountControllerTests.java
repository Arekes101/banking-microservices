package com.bank.account;

import com.bank.account.client.CustomerServiceClient;
import com.bank.account.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountControllerTests {

    @Autowired
    MockMvc mvc;
    @MockitoBean
    CustomerServiceClient customers;

    @Test
    void opensOneAccountOfEachType() throws Exception {
        open(501, "SAVINGS", "25.00").andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ACTIVE"));
        open(501, "SAVINGS", "25.00").andExpect(status().isConflict());
        open(501, "CURRENT", "25.00").andExpect(status().isCreated());
    }

    @Test
    void refusesUnknownCustomersAndNegativeBalances() throws Exception {
        doThrow(new ResourceNotFoundException("Customer not found")).when(customers).requireCustomer(404L);
        open(404, "SAVINGS", "0").andExpect(status().isNotFound());
        open(502, "SAVINGS", "-1").andExpect(status().isBadRequest());
    }

    @Test
    void balancesCannotBeSetDirectly() throws Exception {
        mvc.perform(put("/api/v1/accounts/1/balance").contentType(MediaType.APPLICATION_JSON)
                .content("{\"balance\": 1000000}")).andExpect(status().isNotFound());
        mvc.perform(get("/api/v1/accounts/999999")).andExpect(status().isNotFound());
    }

    private ResultActions open(long customer, String type, String balance) throws Exception {
        return mvc.perform(post("/api/v1/accounts").contentType(MediaType.APPLICATION_JSON).content("""
                {"customerId": %d, "accountType": "%s", "balance": %s}""".formatted(customer, type, balance)));
    }
}
