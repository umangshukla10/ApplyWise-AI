package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.ResumeMatchRequest;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.JobType;
import com.jobtracker.backend.model.Resume;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.ResumeRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.security.JwtService;
import org.junit.jupiter.api.AfterEach;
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
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AiControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ResumeRepository resumeRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private com.jobtracker.backend.repository.SavedQuestionRepository savedQuestionRepository;

    @Autowired
    private com.jobtracker.backend.repository.InterviewRepository interviewRepository;

    @Autowired
    private JwtService jwtService;

    private User testUser;
    private String userToken;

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
                .password("$2a$10$abcdefghijklmnopqrstuvwxyzABCDEF")
                .build());

        userToken = jwtService.generateToken(testUser.getEmail());
    }

    @AfterEach
    void tearDown() {
        interviewRepository.deleteAll();
        savedQuestionRepository.deleteAll();
        resumeRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    @DisplayName("POST /api/ai/match returns 200 OK and match metrics for active resume")
    void testMatchResumeWithActiveResumeSuccess() throws Exception {
        resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("Alice_Backend_Resume.pdf")
                .storedFileName("uuid-alice.pdf")
                .fileType("application/pdf")
                .fileSize(1500L)
                .storagePath("/tmp/uuid-alice.pdf")
                .extractedText("Senior Java Developer with deep expertise in Spring Boot, PostgreSQL, Docker, and Microservices.")
                .version(1)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());

        ResumeMatchRequest request = ResumeMatchRequest.builder()
                .jobDescription("Seeking Senior Java Backend Engineer experienced with Spring Boot, PostgreSQL, Docker, and Kubernetes.")
                .build();

        mockMvc.perform(post("/api/ai/match")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.matchedSkills", hasItem("Java")))
                .andExpect(jsonPath("$.data.matchedSkills", hasItem("Spring Boot")))
                .andExpect(jsonPath("$.data.matchedSkills", hasItem("PostgreSQL")))
                .andExpect(jsonPath("$.data.missingSkills", hasItem("Kubernetes")))
                .andExpect(jsonPath("$.data.disclaimer", notNullValue()))
                .andExpect(jsonPath("$.data.improvementSuggestions", not(empty())));
    }

    @Test
    @DisplayName("POST /api/ai/match matches against saved job application ID")
    void testMatchResumeWithApplicationIdSuccess() throws Exception {
        resumeRepository.save(Resume.builder()
                .user(testUser)
                .fileName("Alice_Resume.pdf")
                .storedFileName("uuid-app.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath("/tmp/uuid-app.pdf")
                .extractedText("Java and Spring Boot software engineer.")
                .version(1)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build());

        JobApplication app = applicationRepository.save(JobApplication.builder()
                .user(testUser)
                .companyName("Stripe")
                .jobRole("Backend Engineer")
                .jobDescription("Stripe is looking for a Backend Engineer skilled in Java, Spring Boot, and AWS.")
                .jobType(JobType.FULL_TIME)
                .applicationDate(LocalDate.now())
                .build());

        ResumeMatchRequest request = ResumeMatchRequest.builder()
                .applicationId(app.getId())
                .build();

        mockMvc.perform(post("/api/ai/match")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success", is(true)))
                .andExpect(jsonPath("$.data.companyName", is("Stripe")))
                .andExpect(jsonPath("$.data.jobRole", is("Backend Engineer")))
                .andExpect(jsonPath("$.data.matchedSkills", hasItem("Java")));
    }

    @Test
    @DisplayName("POST /api/ai/match returns 400 Bad Request when user has no active resume")
    void testMatchResumeWithoutResumeFails() throws Exception {
        ResumeMatchRequest request = ResumeMatchRequest.builder()
                .jobDescription("Java Backend Developer")
                .build();

        mockMvc.perform(post("/api/ai/match")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success", is(false)))
                .andExpect(jsonPath("$.message", containsString("No active resume found")));
    }

    @Test
    @DisplayName("POST /api/ai/match returns 401 Unauthorized when unauthenticated")
    void testMatchResumeUnauthenticated() throws Exception {
        mockMvc.perform(post("/api/ai/match")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }
}
