package com.campus.lostfound.config;

import com.campus.lostfound.entity.User;
import com.campus.lostfound.enums.Role;
import com.campus.lostfound.enums.UserStatus;
import com.campus.lostfound.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Bootstraps an initial production administrator when ADMIN_EMAIL and ADMIN_PASSWORD are provided.
 */
@Component
@Order(1)
public class AdminBootstrapInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminName;
    private final String adminRoll;

    public AdminBootstrapInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin-email:}") String adminEmail,
            @Value("${app.bootstrap.admin-password:}") String adminPassword,
            @Value("${app.bootstrap.admin-name:Campus Security Admin}") String adminName,
            @Value("${app.bootstrap.admin-roll:ADMIN001}") String adminRoll
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim().toLowerCase(Locale.ROOT);
        this.adminPassword = adminPassword == null ? "" : adminPassword;
        this.adminName = adminName;
        this.adminRoll = adminRoll;
    }

    @Override
    public void run(String... args) {
        if (adminEmail.isEmpty() || adminPassword.isEmpty()) {
            return;
        }
        if (adminPassword.length() < 8) {
            log.warn("Skipping ADMIN_EMAIL bootstrap because ADMIN_PASSWORD is shorter than 8 characters.");
            return;
        }
        if (userRepository.existsByCollegeEmailIgnoreCase(adminEmail) || userRepository.existsByRollNumberIgnoreCase(adminRoll)) {
            return;
        }

        User admin = User.builder()
                .fullName(adminName)
                .collegeEmail(adminEmail)
                .rollNumber(adminRoll)
                .passwordHash(passwordEncoder.encode(adminPassword))
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .verifiedBadge(true)
                .build();
        userRepository.save(admin);
        log.info("Bootstrapped initial administrator account for {}", adminEmail);
    }
}
