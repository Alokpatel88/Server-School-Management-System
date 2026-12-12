package com.sms.fee.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeeStructureRepository extends JpaRepository<FeeStructure, Long> {
    List<FeeStructure> findByAcademicYearIdAndClassId(Long academicYearId, String classId);
    List<FeeStructure> findByClassId(String classId);
}
