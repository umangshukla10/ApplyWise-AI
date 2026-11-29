package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.ApplicationRequest;
import com.jobtracker.backend.dto.StatusUpdateRequest;
import com.jobtracker.backend.model.ApplicationStatus;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.JobType;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApplicationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private com.jobtracker.backend.repository.ResumeRepository resumeRepository;

    @Autowired
    private com.jobtracker.backend.repository.SavedQuestionRepository savedQuestionRepository;

    @Autowired
    private com.jobtracker.backend.repository.InterviewRepository interviewRepository;

    @Autowired
    private JwtService jwtService;

    private String userToken;
    private String otherUserToken;
    private User testUser;
    private User otherUser;

    @BeforeEach
    void setUp() {
        interviewRepository.deleteAll();
        savedQuestionRepository.deleteAll();
        resumeRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();

        testUser = userRepository.save(User.builder()
                .name("Alice")
                .email("alice@applywise.ai")
                .password("$2a$10$hashedpassword")
                .build());

        otherUser = userRepository.save(User.builder()
                .name("Bob")
                .email("bob@applywise.ai")
                .password("$2a$10$hashedpassword")
                .build());

        userToken = "Bearer " + jwtService.generateToken(testUser.getEmail());
        otherUserToken = "Bearer " + jwtService.generateToken(otherUser.getEmail());
    }

    @Test
    @DisplayName("Should create application and return 201 Created with ApiResponse")
    void testCreateApplication() throws Exception {
        ApplicationRequest request = ApplicationRequest.builder()
                .companyName("Microsoft")
                .jobRole("Cloud Architect")
                .jobDescription("Azure and Spring Cloud")
                .location("Redmond, WA")
                .jobType(JobType.FULL_TIME)
                .salaryRange("$160k - $190k")
                .applicationDate(LocalDate.of(2026, 4, 1))
                .status(ApplicationStatus.APPLIED)
                .notes("Interview coming up")
                .build();

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.companyName", is("Microsoft")))
                .andExpect(jsonPath("$.data.jobRole", is("Cloud Architect")))
                .andExpect(jsonPath("$.data.status", is("Applied")));
    }

    @Test
    @DisplayName("Should search and paginate applications with query parameters")
    void testSearchAndPagination() throws Exception {
        applicationRepository.save(JobApplication.builder()
                .companyName("Google")
                .jobRole("Senior Engineer")
                .applicationDate(LocalDate.now())
                .status(ApplicationStatus.APPLIED)
                .jobType(JobType.FULL_TIME)
                .user(testUser)
                .build());

        applicationRepository.save(JobApplication.builder()
                .companyName("Netflix")
                .jobRole("Frontend Lead")
                .applicationDate(LocalDate.now().minusDays(1))
                .status(ApplicationStatus.INTERVIEW)
                .jobType(JobType.REMOTE)
                .user(testUser)
                .build());

        // Search for 'Google' with status 'APPLIED'
        mockMvc.perform(get("/api/applications")
                        .header("Authorization", userToken)
                        .param("page", "0")
                        .param("size", "10")
                        .param("search", "Google")
                        .param("status", "APPLIED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.totalElements", is(1)))
                .andExpect(jsonPath("$.data.content[0].companyName", is("Google")));
    }

    @Test
    @DisplayName("Should update application status via PATCH endpoint")
    void testUpdateStatus() throws Exception {
        JobApplication app = applicationRepository.save(JobApplication.builder()
                .companyName("Stripe")
                .jobRole("Backend Engineer")
                .applicationDate(LocalDate.now())
                .status(ApplicationStatus.APPLIED)
                .user(testUser)
                .build());

        StatusUpdateRequest statusRequest = new StatusUpdateRequest(ApplicationStatus.SHORTLISTED);

        mockMvc.perform(patch("/api/applications/" + app.getId() + "/status")
                        .header("Authorization", userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(statusRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.status", is("Shortlisted")));
    }

    @Test
    @DisplayName("Should prevent User B from accessing or updating User A's application")
    void testUserTenantIsolation() throws Exception {
        JobApplication aliceApp = applicationRepository.save(JobApplication.builder()
                .companyName("Oracle")
                .jobRole("Java Architect")
                .applicationDate(LocalDate.now())
                .status(ApplicationStatus.APPLIED)
                .user(testUser)
                .build());

        // Bob tries to GET Alice's application
        mockMvc.perform(get("/api/applications/" + aliceApp.getId())
                        .header("Authorization", otherUserToken))
                .andExpect(status().isUnauthorized());

        // Bob tries to DELETE Alice's application
        mockMvc.perform(delete("/api/applications/" + aliceApp.getId())
                        .header("Authorization", otherUserToken))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Should return 400 Bad Request when creating application with empty company name")
    void testCreateValidationFailure() throws Exception {
        ApplicationRequest invalidRequest = ApplicationRequest.builder()
                .companyName("")
                .jobRole("")
                .build();

        mockMvc.perform(post("/api/applications")
                        .header("Authorization", userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidRequest)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)));
    }

    @org.junit.jupiter.api.AfterEach
    void tearDown() {
        interviewRepository.deleteAll();
        savedQuestionRepository.deleteAll();
        resumeRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();
    }
}
