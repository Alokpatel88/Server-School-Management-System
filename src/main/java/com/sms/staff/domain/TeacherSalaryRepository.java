package com.sms.staff.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TeacherSalaryRepository extends JpaRepository<TeacherSalary, Long> {
    boolean existsByTeacherIdAndSalaryMonthAndSalaryYear(Long teacherId, int month, int year);
    Optional<TeacherSalary> findByTeacherIdAndSalaryMonthAndSalaryYear(Long teacherId, int month, int year);
    List<TeacherSalary> findBySalaryMonthAndSalaryYearOrderByTeacherIdAsc(int month, int year);
    List<TeacherSalary> findByTeacherIdOrderBySalaryYearDescSalaryMonthDesc(Long teacherId);
}
