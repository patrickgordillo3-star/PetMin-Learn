package com.petmin.learn.store;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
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
                .requestMatchers(HttpMethod.GET, "/", "/tienda", "/healthz", "/shop/**", "/css/**").permitAll()
                .requestMatchers(HttpMethod.HEAD, "/", "/tienda", "/healthz", "/shop/**", "/css/**").permitAll()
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
    UserDetailsService administrativeUsers(AdminUserRepository users) {
        return username -> users.findByUsernameIgnoreCase(username)
                .map(user -> User.withUsername(user.username()).password(user.passwordHash())
                        .roles(user.role()).disabled(!user.enabled()).build())
                .orElseThrow(() -> new UsernameNotFoundException("Cuenta administrativa no encontrada."));
    }
}
