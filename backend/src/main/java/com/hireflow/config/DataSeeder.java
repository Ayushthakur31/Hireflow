package com.hireflow.config;

import com.hireflow.entity.AccountStatus;
import com.hireflow.entity.Role;
import com.hireflow.entity.User;
import com.hireflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Optional environment-gated bootstrapper for creating an initial ADMIN user when
 * HIREFLOW_SEED_ENABLED=true and HIREFLOW_SEED_PASSWORD is provided.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "hireflow.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${hireflow.seed.demo-password:}")
    private String seedPassword;

    @Override
    public void run(String... args) {
        if (seedPassword == null || seedPassword.isBlank()) {
            log.warn("HIREFLOW_SEED_ENABLED is true, but HIREFLOW_SEED_PASSWORD is blank; skipping admin bootstrap.");
            return;
        }
        String adminEmail = "admin@hireflow.local";
        if (!userRepository.existsByEmailIgnoreCase(adminEmail)) {
            userRepository.save(User.builder()
                    .email(adminEmail)
                    .fullName("HireFlow Platform Admin")
                    .passwordHash(passwordEncoder.encode(seedPassword))
                    .role(Role.ADMIN)
                    .accountStatus(AccountStatus.ACTIVE)
                    .build());
            log.info("Bootstrapped initial ADMIN account: {}", adminEmail);
        }
    }
}
