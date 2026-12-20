package com.college.sms.controller;

import com.college.sms.model.Student;
import com.college.sms.repository.StudentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.ObjectMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StudentControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private StudentRepository studentRepository;

    @BeforeEach
    void setUp() {
        studentRepository.deleteAll();
    }

    @Test
    void createStudentReturnsCreatedAndPersistsNormalizedStudent() throws Exception {
        Student request = new Student("  Aarav ", " Sharma ", "AARAV@COLLEGE.EDU", " Computer Science ", 2025);
        request.setId(500L);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/students/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("Aarav"))
                .andExpect(jsonPath("$.lastName").value("Sharma"))
                .andExpect(jsonPath("$.email").value("aarav@college.edu"))
                .andExpect(jsonPath("$.course").value("Computer Science"))
                .andExpect(jsonPath("$.enrollmentYear").value(2025));

        assertThat(studentRepository.count()).isEqualTo(1);
    }

    @Test
    void createStudentRejectsInvalidPayload() throws Exception {
        Student invalid = new Student("", "Sharma", "not-an-email", "", 1999);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Validation Failed"))
                .andExpect(jsonPath("$.fieldErrors.firstName").exists())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.course").exists())
                .andExpect(jsonPath("$.fieldErrors.enrollmentYear").exists());
    }

    @Test
    void createStudentReturnsConflictForDuplicateEmail() throws Exception {
        studentRepository.save(new Student("Aarav", "Sharma", "aarav@college.edu", "Computer Science", 2025));

        Student duplicate = new Student("Riya", "Sen", "AARAV@college.edu", "Mathematics", 2026);

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(duplicate)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value(containsString("aarav@college.edu")))
                .andExpect(jsonPath("$.fieldErrors").doesNotExist());
    }

    @Test
    void getAllStudentsReturnsAllPersistedStudents() throws Exception {
        studentRepository.save(new Student("Aarav", "Sharma", "aarav@college.edu", "Computer Science", 2025));
        studentRepository.save(new Student("Diya", "Patel", "diya@college.edu", "Electronics", 2024));

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].email").value("aarav@college.edu"))
                .andExpect(jsonPath("$[1].email").value("diya@college.edu"));
    }

    @Test
    void getStudentByIdReturnsStudentOrNotFound() throws Exception {
        Student saved = studentRepository.save(
                new Student("Aarav", "Sharma", "aarav@college.edu", "Computer Science", 2025)
        );

        mockMvc.perform(get("/api/students/{id}", saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(saved.getId()))
                .andExpect(jsonPath("$.email").value("aarav@college.edu"));

        mockMvc.perform(get("/api/students/{id}", 99999L))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value(containsString("99999")));

        mockMvc.perform(get("/api/students/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void createStudentRejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid-json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));
    }

    @Test
    void updateStudentUpdatesExistingRecordAndRejectsDuplicateOrMissing() throws Exception {
        Student first = studentRepository.save(
                new Student("Aarav", "Sharma", "aarav@college.edu", "Computer Science", 2024)
        );
        studentRepository.save(
                new Student("Diya", "Patel", "diya@college.edu", "Electronics", 2024)
        );

        Student validUpdate = new Student("Aarav", "Verma", "AARAV@COLLEGE.EDU", "Data Science", 2025);
        mockMvc.perform(put("/api/students/{id}", first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdate)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.lastName").value("Verma"))
                .andExpect(jsonPath("$.email").value("aarav@college.edu"))
                .andExpect(jsonPath("$.course").value("Data Science"))
                .andExpect(jsonPath("$.enrollmentYear").value(2025));

        Student conflictingEmail = new Student("Aarav", "Verma", "DIYA@college.edu", "Data Science", 2025);
        mockMvc.perform(put("/api/students/{id}", first.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(conflictingEmail)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(put("/api/students/{id}", 99999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdate)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void deleteStudentRemovesExistingStudentAndReturnsNotFoundForMissing() throws Exception {
        Student saved = studentRepository.save(
                new Student("Aarav", "Sharma", "aarav@college.edu", "Computer Science", 2025)
        );

        mockMvc.perform(delete("/api/students/{id}", saved.getId()))
                .andExpect(status().isNoContent());

        assertThat(studentRepository.existsById(saved.getId())).isFalse();

        mockMvc.perform(get("/api/students/{id}", saved.getId()))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/students/{id}", saved.getId()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
