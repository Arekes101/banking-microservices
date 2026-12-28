package com.bank.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthServiceTests {

    @Autowired
    MockMvc mvc;

    @Test
    void registersWithoutExposingThePassword() throws Exception {
        register("asha", "asha@example.com", "correct-horse")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void refusesDuplicateUsernames() throws Exception {
        register("ravi", "ravi@example.com", "correct-horse").andExpect(status().isCreated());
        register("ravi", "other@example.com", "correct-horse").andExpect(status().isConflict());
    }

    @Test
    void refusesShortPasswords() throws Exception {
        register("mina", "mina@example.com", "short").andExpect(status().isBadRequest());
    }

    @Test
    void logsInOnlyWithTheRightPassword() throws Exception {
        register("dev", "dev@example.com", "correct-horse").andExpect(status().isCreated());
        login("dev", "correct-horse").andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
        login("dev", "wrong-password").andExpect(status().isUnauthorized());
        login("nobody", "wrong-password").andExpect(status().isUnauthorized());
    }

    @Test
    void createsTheConfiguredAdmin() throws Exception {
        login("admin", "test-admin-password").andExpect(status().isOk());
    }

    private ResultActions register(String username, String email, String password) throws Exception {
        return send("register", """
                {"username": "%s", "email": "%s", "password": "%s"}""".formatted(username, email, password));
    }

    private ResultActions login(String username, String password) throws Exception {
        return send("login", """
                {"username": "%s", "password": "%s"}""".formatted(username, password));
    }

    private ResultActions send(String action, String body) throws Exception {
        return mvc.perform(post("/api/v1/auth/" + action).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
