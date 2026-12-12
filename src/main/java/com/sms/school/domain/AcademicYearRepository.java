package com.sms.school.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface AcademicYearRepository extends JpaRepository<AcademicYear, Long> {
    Optional<AcademicYear> findByActiveTrue();

    @Modifying
    @Query("UPDATE AcademicYear a SET a.active = false WHERE a.active = true")
    void deactivateAll();
}
