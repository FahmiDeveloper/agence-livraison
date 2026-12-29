package com.colisflow.repository;

import com.colisflow.entity.User;
import com.colisflow.entity.enums.Role;
import com.colisflow.entity.enums.UserStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleOrderByCreatedAtDesc(Role role);
    List<User> findByRoleAndStatusOrderByFullNameAsc(Role role, UserStatus status);
    List<User> findAllByOrderByCreatedAtDesc();
    long countByRole(Role role);
    long countByRoleAndStatus(Role role, UserStatus status);
}
