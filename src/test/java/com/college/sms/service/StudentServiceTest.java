package com.college.sms.service;

import com.college.sms.exception.DuplicateEmailException;
import com.college.sms.exception.StudentNotFoundException;
import com.college.sms.model.Student;
import com.college.sms.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock
    private StudentRepository studentRepository;

    @InjectMocks
    private StudentService studentService;

    @Test
    void createStudentNormalizesFieldsAndIgnoresSuppliedId() {
        Student request = new Student("  Aarav ", " Sharma ", " AARAV.SHARMA@COLLEGE.EDU ", " Computer Science ", 2025);
        request.setId(999L);

        when(studentRepository.existsByEmailIgnoreCase("aarav.sharma@college.edu")).thenReturn(false);
        when(studentRepository.save(any(Student.class))).thenAnswer(invocation -> {
            Student saved = invocation.getArgument(0);
            saved.setId(1L);
            return saved;
        });

        Student result = studentService.createStudent(request);

        ArgumentCaptor<Student> captor = ArgumentCaptor.forClass(Student.class);
        verify(studentRepository).save(captor.capture());
        Student persisted = captor.getValue();

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(persisted.getFirstName()).isEqualTo("Aarav");
        assertThat(persisted.getLastName()).isEqualTo("Sharma");
        assertThat(persisted.getEmail()).isEqualTo("aarav.sharma@college.edu");
        assertThat(persisted.getCourse()).isEqualTo("Computer Science");
        assertThat(persisted.getEnrollmentYear()).isEqualTo(2025);
    }

    @Test
    void createStudentThrowsWhenEmailAlreadyExists() {
        Student request = new Student("Aarav", "Sharma", "Aarav@College.edu", "CS", 2025);
        when(studentRepository.existsByEmailIgnoreCase("aarav@college.edu")).thenReturn(true);

        assertThatThrownBy(() -> studentService.createStudent(request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("aarav@college.edu");

        verify(studentRepository, never()).save(any());
    }

    @Test
    void getAllStudentsReturnsAscendingOrderById() {
        Student first = new Student("Aarav", "Sharma", "aarav@college.edu", "CS", 2025);
        first.setId(1L);
        Student second = new Student("Diya", "Patel", "diya@college.edu", "ECE", 2024);
        second.setId(2L);

        when(studentRepository.findAll(Sort.by(Sort.Direction.ASC, "id"))).thenReturn(List.of(first, second));

        List<Student> students = studentService.getAllStudents();

        assertThat(students).hasSize(2).containsExactly(first, second);
    }

    @Test
    void getStudentByIdThrowsWhenNotFound() {
        when(studentRepository.findById(42L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.getStudentById(42L))
                .isInstanceOf(StudentNotFoundException.class)
                .hasMessageContaining("42");
    }

    @Test
    void updateStudentUpdatesFieldsWhenValid() {
        Student existing = new Student("Aarav", "Sharma", "aarav@college.edu", "CS", 2024);
        existing.setId(1L);
        Student request = new Student(" Aarav ", " Verma ", " AARAV@COLLEGE.EDU ", " Data Science ", 2025);

        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.existsByEmailIgnoreCaseAndIdNot("aarav@college.edu", 1L)).thenReturn(false);
        when(studentRepository.save(existing)).thenReturn(existing);

        Student updated = studentService.updateStudent(1L, request);

        assertThat(updated.getLastName()).isEqualTo("Verma");
        assertThat(updated.getEmail()).isEqualTo("aarav@college.edu");
        assertThat(updated.getCourse()).isEqualTo("Data Science");
        assertThat(updated.getEnrollmentYear()).isEqualTo(2025);
    }

    @Test
    void updateStudentThrowsWhenEmailBelongsToAnotherStudent() {
        Student existing = new Student("Aarav", "Sharma", "aarav@college.edu", "CS", 2024);
        existing.setId(1L);
        Student request = new Student("Aarav", "Sharma", "diya@college.edu", "CS", 2024);

        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));
        when(studentRepository.existsByEmailIgnoreCaseAndIdNot("diya@college.edu", 1L)).thenReturn(true);

        assertThatThrownBy(() -> studentService.updateStudent(1L, request))
                .isInstanceOf(DuplicateEmailException.class)
                .hasMessageContaining("diya@college.edu");

        verify(studentRepository, never()).save(any());
    }

    @Test
    void deleteStudentDeletesExistingStudent() {
        Student existing = new Student("Aarav", "Sharma", "aarav@college.edu", "CS", 2024);
        existing.setId(1L);
        when(studentRepository.findById(1L)).thenReturn(Optional.of(existing));

        studentService.deleteStudent(1L);

        verify(studentRepository).delete(existing);
    }

    @Test
    void deleteStudentThrowsWhenNotFound() {
        when(studentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> studentService.deleteStudent(99L))
                .isInstanceOf(StudentNotFoundException.class)
                .hasMessageContaining("99");

        verify(studentRepository, never()).delete(any());
    }
}
