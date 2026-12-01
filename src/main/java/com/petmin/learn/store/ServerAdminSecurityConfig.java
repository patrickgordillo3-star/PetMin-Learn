package com.petmin.learn.store;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

/** Public deployment never relies on the reverse proxy's loopback address. */
@Configuration
@Profile("server")
public class ServerAdminSecurityConfig {
    @Bean @Order(2)
    SecurityFilterChain administrativeWeb(HttpSecurity http) throws Exception {
        return http.authorizeHttpRequests(auth -> auth
                .requestMatchers("/tienda", "/shop/**", "/css/**", "/error").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .httpBasic(basic -> basic.realmName("PetMin Learn - Administracion"))
            .build(); // Keep CSRF protection for administrative forms.
    }

    @Bean
    PasswordEncoder administrativePasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService administrativeUsers(
            @Value("${petmin.admin.username}") String username,
            @Value("${petmin.admin.password-hash}") String passwordHash) {
        if (!username.matches("[A-Za-z0-9_.-]{3,40}") ||
                !passwordHash.matches("\\$2[aby]\\$[0-9]{2}\\$.{53}")) {
            throw new IllegalArgumentException("Configura usuario administrativo y hash BCrypt válidos.");
        }
        return new InMemoryUserDetailsManager(User.withUsername(username)
                .password(passwordHash).roles("ADMIN").build());
    }
}
