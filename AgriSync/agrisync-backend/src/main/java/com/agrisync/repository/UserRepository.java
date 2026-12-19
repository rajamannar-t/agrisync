package com.agrisync.repository;

import com.agrisync.entity.User;
import com.agrisync.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByPhone(String phone);
    List<User> findByRoleOrderByCreatedAtDesc(UserRole role);
    long countByRole(UserRole role);
    long countByRoleAndActiveTrue(UserRole role);
}
