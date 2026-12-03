package com.petmin.learn.store;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Profile("!migrate-h2")
@Order(0)
class AdminUserBootstrap implements ApplicationRunner {
    private final AdminUserRepository users;
    private final String username;
    private final String passwordHash;
    private final Environment environment;

    AdminUserBootstrap(AdminUserRepository users, @Value("${petmin.admin.username}") String username,
                       @Value("${petmin.admin.password-hash}") String passwordHash, Environment environment) {
        this.users = users;
        this.username = username;
        this.passwordHash = passwordHash;
        this.environment = environment;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!username.isBlank() || !passwordHash.isBlank()) {
            if (!username.matches("[A-Za-z0-9_.-]{3,40}") ||
                    !passwordHash.matches("\\$2[aby]\\$(0[4-9]|[12][0-9]|3[01])\\$[./A-Za-z0-9]{53}")) {
                throw new IllegalArgumentException("Configura usuario administrativo y hash BCrypt válidos.");
            }
            if (users.findByUsernameIgnoreCase(username).isEmpty()) {
                users.saveAndFlush(new AdminUser(username, passwordHash));
            }
        }
        if (environment.matchesProfiles("server") && !users.existsByRoleAndEnabledTrue("ADMIN")) {
            throw new IllegalStateException("Configura una cuenta ADMIN inicial para el perfil server.");
        }
    }
}
