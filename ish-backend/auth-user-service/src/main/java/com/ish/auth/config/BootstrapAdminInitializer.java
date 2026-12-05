package com.ish.auth.config;

import com.ish.auth.entity.Role;
import com.ish.auth.entity.User;
import com.ish.auth.repository.RoleRepository;
import com.ish.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

/**
 * Optionally provisions an initial ROLE_SYS_ADMIN account on an empty database when
 * ISH_BOOTSTRAP_ADMIN_USERNAME and ISH_BOOTSTRAP_ADMIN_PASSWORD are explicitly supplied.
 * Never embeds hardcoded passwords in source or migration scripts.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BootstrapAdminInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${ish.bootstrap.admin.username:}")
    private String adminUsername;

    @Value("${ish.bootstrap.admin.email:admin@ish-benefits.local}")
    private String adminEmail;

    @Value("${ish.bootstrap.admin.password:}")
    private String adminPassword;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (adminUsername == null || adminUsername.isBlank()
                || adminPassword == null || adminPassword.isBlank()) {
            return;
        }
        if (userRepository.count() > 0) {
            return;
        }

        Role sysAdminRole = roleRepository.findByName("ROLE_SYS_ADMIN").orElse(null);
        if (sysAdminRole == null) {
            log.warn("Bootstrap admin skipped because ROLE_SYS_ADMIN is not seeded yet");
            return;
        }

        User admin = User.builder()
                .userUuid(UUID.randomUUID().toString())
                .username(adminUsername.trim())
                .email(adminEmail.trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(adminPassword))
                .firstName("System")
                .lastName("Administrator")
                .active(true)
                .mfaEnabled(false)
                .failedLoginAttempts(0)
                .createdBy("BOOTSTRAP")
                .updatedBy("BOOTSTRAP")
                .roles(Set.of(sysAdminRole))
                .build();

        userRepository.save(admin);
        log.info("Provisioned initial ROLE_SYS_ADMIN user '{}' from externalized configuration", admin.getUsername());
    }
}
