package com.sms.school.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SchoolRepository extends JpaRepository<School, Long> {
    boolean existsBySchoolCodeIgnoreCase(String schoolCode);
    Optional<School> findBySchoolCodeIgnoreCase(String schoolCode);
}
