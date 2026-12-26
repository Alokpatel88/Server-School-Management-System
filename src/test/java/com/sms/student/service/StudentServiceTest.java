package com.sms.student.service;

import static org.mockito.Mockito.when;

import java.awt.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.sms.student.domain.Student;
import com.sms.student.domain.StudentRepository;

@ExtendWith(MockitoExtension.class) // 1. Mockito ko activate karta hai
public class StudentServiceTest {
	@Mock
	private StudentRepository studentRepository; // 2. Nakli (Fake) Repository

	@InjectMocks
	private StudentService studentService; // 3. Asli Service (jisko test karna hai)
	
	@Test
	void listAllIncludingDeleted_shouldReturnAllStudents() {

	    // 1. ARRANGE (Samaan aur condition tayar karo)
	    Student s1 = new Student();
	    s1.setFirstName("Aman");
	    s1.setDeleted(false);

	    Student s2 = new Student();
	    s2.setFirstName("Rahul");
	    s2.setDeleted(true);
	}

	
}
