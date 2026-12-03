package com.petmin.learn.store;

import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.LoginUrlAuthenticationEntryPoint;
import org.springframework.security.web.authentication.logout.SimpleUrlLogoutSuccessHandler;

@Configuration
public class AdminSecurityConfig {
    @Bean @Order(2)
    SecurityFilterChain administrativeWeb(HttpSecurity http) throws Exception {
        var logoutSuccess = new SimpleUrlLogoutSuccessHandler();
        logoutSuccess.setDefaultTargetUrl("/admin/login?logout");
        return http.authorizeHttpRequests(auth -> auth
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers(HttpMethod.GET, "/", "/tienda", "/shop/**", "/css/**").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/", "/tienda", "/shop/**", "/css/**").permitAll()
                .anyRequest().hasRole("ADMIN"))
            .formLogin(form -> form.loginPage("/admin/login").loginProcessingUrl("/admin/login")
                .defaultSuccessUrl("/admin").permitAll())
            .logout(logout -> logout.logoutUrl("/admin/logout").logoutSuccessHandler(logoutSuccess))
            .httpBasic(basic -> basic.realmName("PetMin Learn - Administracion"))
            .exceptionHandling(errors -> errors.authenticationEntryPoint(
                new LoginUrlAuthenticationEntryPoint("/admin/login")))
            .build();
    }

    @Bean
    PasswordEncoder administrativePasswordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    UserDetailsService administrativeUsers(
            @Value("${petmin.admin.username}") String username,
            @Value("${petmin.admin.password-hash}") String passwordHash,
            Environment environment) {
        if (username.isBlank() && passwordHash.isBlank() && !environment.matchesProfiles("server")) {
            return new InMemoryUserDetailsManager();
        }
        if (!username.matches("[A-Za-z0-9_.-]{3,40}") ||
                !passwordHash.matches("\\$2[aby]\\$[0-9]{2}\\$.{53}")) {
            throw new IllegalArgumentException("Configura usuario administrativo y hash BCrypt válidos.");
        }
        return new InMemoryUserDetailsManager(User.withUsername(username)
                .password(passwordHash).roles("ADMIN").build());
    }
}
