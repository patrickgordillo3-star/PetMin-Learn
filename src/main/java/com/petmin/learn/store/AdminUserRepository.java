package com.petmin.learn.store;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AdminUserRepository extends JpaRepository<AdminUser, String> {
    Optional<AdminUser> findByUsernameIgnoreCase(String username);
    boolean existsByRoleAndEnabledTrue(String role);
}
