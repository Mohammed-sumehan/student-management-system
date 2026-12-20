package com.college.sms.service;

import com.college.sms.exception.DuplicateEmailException;
import com.college.sms.exception.StudentNotFoundException;
import com.college.sms.model.Student;
import com.college.sms.repository.StudentRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    @Transactional
    public Student createStudent(Student request) {
        String normalizedEmail = normalizeEmail(request.getEmail());
        if (studentRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        // Copy only editable fields so client-supplied IDs are ignored on create.
        Student student = new Student(
                request.getFirstName().trim(),
                request.getLastName().trim(),
                normalizedEmail,
                request.getCourse().trim(),
                request.getEnrollmentYear()
        );
        return studentRepository.save(student);
    }

    @Transactional(readOnly = true)
    public List<Student> getAllStudents() {
        return studentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
    }

    @Transactional(readOnly = true)
    public Student getStudentById(Long id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new StudentNotFoundException(id));
    }

    @Transactional
    public Student updateStudent(Long id, Student request) {
        Student existing = getStudentById(id);
        String normalizedEmail = normalizeEmail(request.getEmail());

        if (studentRepository.existsByEmailIgnoreCaseAndIdNot(normalizedEmail, id)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        existing.setFirstName(request.getFirstName().trim());
        existing.setLastName(request.getLastName().trim());
        existing.setEmail(normalizedEmail);
        existing.setCourse(request.getCourse().trim());
        existing.setEnrollmentYear(request.getEnrollmentYear());
        return studentRepository.save(existing);
    }

    @Transactional
    public void deleteStudent(Long id) {
        Student existing = getStudentById(id);
        studentRepository.delete(existing);
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
