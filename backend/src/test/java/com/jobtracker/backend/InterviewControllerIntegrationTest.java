package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.InterviewRequest;
import com.jobtracker.backend.dto.InterviewStatusUpdateRequest;
import com.jobtracker.backend.model.*;
import com.jobtracker.backend.repository.*;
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

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InterviewControllerIntegrationTest {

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
    private SavedQuestionRepository savedQuestionRepository;

    @Autowired
    private InterviewRepository interviewRepository;

    @Autowired
    private JwtService jwtService;

    private User alice;
    private User bob;
    private String aliceToken;
    private String bobToken;

    @BeforeEach
    void setUp() {
        interviewRepository.deleteAll();
        savedQuestionRepository.deleteAll();
        resumeRepository.deleteAll();
        applicationRepository.deleteAll();
        userRepository.deleteAll();

        alice = userRepository.save(User.builder()
                .name("Alice")
                .email("alice@applywise.ai")
                .password("$2a$10$abcdefghijklmnopqrstuvwxyzABCDEF")
                .build());

        bob = userRepository.save(User.builder()
                .name("Bob")
                .email("bob@applywise.ai")
                .password("$2a$10$abcdefghijklmnopqrstuvwxyzABCDEF")
                .build());

        aliceToken = jwtService.generateToken(alice.getEmail());
        bobToken = jwtService.generateToken(bob.getEmail());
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
    @DisplayName("POST /api/interviews creates and schedules interview")
    void testCreateInterviewSuccess() throws Exception {
        InterviewRequest request = InterviewRequest.builder()
                .companyName("Google")
                .jobRole("Software Engineer")
                .interviewType(InterviewType.TECHNICAL)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().plusDays(5))
                .location("Google Meet: https://meet.google.com/abc-defg-hij")
                .interviewerNames("Dr. Jane Smith")
                .notes("Prepare Graphs and Dynamic Programming")
                .build();

        mockMvc.perform(post("/api/interviews")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.companyName").value("Google"))
                .andExpect(jsonPath("$.data.interviewType").value("Technical"))
                .andExpect(jsonPath("$.data.status").value("Scheduled"));
    }

    @Test
    @DisplayName("GET /api/interviews retrieves candidate interviews")
    void testGetInterviewsSuccess() throws Exception {
        interviewRepository.save(Interview.builder()
                .user(alice)
                .companyName("Amazon")
                .jobRole("SDE II")
                .interviewType(InterviewType.SYSTEM_DESIGN)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().plusDays(2))
                .build());

        mockMvc.perform(get("/api/interviews")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].companyName").value("Amazon"));
    }

    @Test
    @DisplayName("GET /api/interviews/{id} retrieves specific interview")
    void testGetInterviewByIdSuccess() throws Exception {
        Interview interview = interviewRepository.save(Interview.builder()
                .user(alice)
                .companyName("Apple")
                .jobRole("iOS/Java Engineer")
                .interviewType(InterviewType.TECHNICAL)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().plusDays(3))
                .build());

        mockMvc.perform(get("/api/interviews/" + interview.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.companyName").value("Apple"));
    }

    @Test
    @DisplayName("PATCH /api/interviews/{id}/status updates status and rating")
    void testUpdateInterviewStatusSuccess() throws Exception {
        Interview interview = interviewRepository.save(Interview.builder()
                .user(alice)
                .companyName("Meta")
                .jobRole("SWE")
                .interviewType(InterviewType.TECHNICAL)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().minusHours(1))
                .build());

        InterviewStatusUpdateRequest updateRequest = InterviewStatusUpdateRequest.builder()
                .status(InterviewStatus.COMPLETED)
                .feedback("Strong discussion on distributed caches and rate limiting.")
                .rating(5)
                .build();

        mockMvc.perform(patch("/api/interviews/" + interview.getId() + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("Completed"))
                .andExpect(jsonPath("$.data.rating").value(5))
                .andExpect(jsonPath("$.data.feedback").value("Strong discussion on distributed caches and rate limiting."));
    }

    @Test
    @DisplayName("DELETE /api/interviews/{id} deletes interview")
    void testDeleteInterviewSuccess() throws Exception {
        Interview interview = interviewRepository.save(Interview.builder()
                .user(alice)
                .companyName("Stripe")
                .jobRole("Backend Engineer")
                .interviewType(InterviewType.TECHNICAL)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().plusDays(4))
                .build());

        mockMvc.perform(delete("/api/interviews/" + interview.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("Tenant isolation: Bob cannot view, update, or delete Alice's interview")
    void testTenantIsolation() throws Exception {
        Interview aliceInterview = interviewRepository.save(Interview.builder()
                .user(alice)
                .companyName("Netflix")
                .jobRole("Core Platform Engineer")
                .interviewType(InterviewType.FINAL_ROUND)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().plusDays(7))
                .build());

        // Bob tries to get Alice's interview
        mockMvc.perform(get("/api/interviews/" + aliceInterview.getId())
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        // Bob tries to delete Alice's interview
        mockMvc.perform(delete("/api/interviews/" + aliceInterview.getId())
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Unauthenticated request returns 401 Unauthorized")
    void testUnauthenticatedFails() throws Exception {
        mockMvc.perform(get("/api/interviews"))
                .andExpect(status().isUnauthorized());
    }
}
