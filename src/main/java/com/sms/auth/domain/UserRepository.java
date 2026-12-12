package com.sms.auth.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByRole(String role);
    Page<User> findBySchoolCode(String schoolCode, Pageable pageable);
    Page<User> findBySchoolCodeAndRole(String schoolCode, String role, Pageable pageable);
}
