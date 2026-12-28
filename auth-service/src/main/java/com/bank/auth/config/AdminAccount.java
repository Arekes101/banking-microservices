package com.bank.auth.config;

import com.bank.auth.dto.RegisterRequest;
import com.bank.auth.repository.UserRepository;
import com.bank.auth.service.AuthService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Creates the first admin at startup when ADMIN_PASSWORD is set. Public registration only creates normal users. */
@Component
@ConditionalOnExpression("!'${admin.password:}'.isEmpty()")
public class AdminAccount implements ApplicationRunner {

    private final AuthService authService;
    private final UserRepository userRepository;
    private final RegisterRequest admin;

    public AdminAccount(AuthService authService,
                        UserRepository userRepository,
                        @Value("${admin.username}") String username,
                        @Value("${admin.email}") String email,
                        @Value("${admin.password}") String password) {
        this.authService = authService;
        this.userRepository = userRepository;
        this.admin = new RegisterRequest(username, email, password);
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!userRepository.existsByUsername(admin.username())) {
            authService.create(admin, "ADMIN");
        }
    }
}
