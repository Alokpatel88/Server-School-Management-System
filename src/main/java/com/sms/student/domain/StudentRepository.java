package com.sms.student.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long>, JpaSpecificationExecutor<Student> {
	boolean existsByAdmissionNoIgnoreCase(String admissionNo);

	Page<Student> findByClassIdIgnoreCaseAndStatus(String classId, String status, Pageable pageable);

	Page<Student> findByClassIdIgnoreCase(String classId, Pageable pageable);

	Page<Student> findByClassIdIgnoreCaseAndSectionIgnoreCaseAndStatus(String classId, String section, String status,
			Pageable pageable);

	Page<Student> findByClassIdIgnoreCaseAndSectionIgnoreCase(String classId, String section, Pageable pageable);

	Page<Student> findByStatus(String status, Pageable pageable);

	List<Student> findByClassIdIgnoreCaseAndStatusOrderByRollNumberAscFirstNameAsc(String classId, String status);

	long countByClassIdIgnoreCaseAndStatus(String classId, String status);

	long countByClassIdIgnoreCaseAndSectionIgnoreCaseAndStatus(String classId, String section, String status);
	
	@Query(value = "SELECT * FROM students", nativeQuery = true)
	List<Student> findAllIncludingDeleted();
	
	@Query(value = "SELECT * FROM students WHERE deleted = true", nativeQuery = true)
	List<Student> findAllDeleted();


}
