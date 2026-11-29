package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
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
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DashboardControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JobApplicationRepository applicationRepository;

    @Autowired
    private ResumeRepository resumeRepository;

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
    @DisplayName("GET /api/dashboard/stats calculates candidate metrics correctly")
    void testGetDashboardStatsSuccess() throws Exception {
        // Alice: 4 applications (1 Applied, 1 Shortlisted, 1 Interview, 1 Offered)
        applicationRepository.save(JobApplication.builder()
                .user(alice)
                .companyName("Google")
                .jobRole("SWE")
                .status(ApplicationStatus.APPLIED)
                .applicationDate(LocalDate.now())
                .build());

        applicationRepository.save(JobApplication.builder()
                .user(alice)
                .companyName("Amazon")
                .jobRole("SDE II")
                .status(ApplicationStatus.SHORTLISTED)
                .applicationDate(LocalDate.now())
                .build());

        applicationRepository.save(JobApplication.builder()
                .user(alice)
                .companyName("Meta")
                .jobRole("SWE")
                .status(ApplicationStatus.INTERVIEW)
                .applicationDate(LocalDate.now())
                .build());

        applicationRepository.save(JobApplication.builder()
                .user(alice)
                .companyName("Apple")
                .jobRole("Platform Engineer")
                .status(ApplicationStatus.OFFERED)
                .applicationDate(LocalDate.now())
                .build());

        // Alice: 1 active resume
        resumeRepository.save(Resume.builder()
                .user(alice)
                .fileName("Alice_Resume_v2.pdf")
                .storedFileName("stored-alice.pdf")
                .fileType("application/pdf")
                .fileSize(1024L)
                .storagePath("uploads/resumes/1/stored-alice.pdf")
                .wordCount(450)
                .version(2)
                .isActive(true)
                .build());

        // Alice: 1 upcoming interview
        interviewRepository.save(Interview.builder()
                .user(alice)
                .companyName("Meta")
                .jobRole("SWE")
                .interviewType(InterviewType.TECHNICAL)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().plusDays(2))
                .build());

        // Alice: 2 saved questions (1 mastered, 1 needs practice)
        savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("Java Memory Model")
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.SENIOR)
                .isMastered(true)
                .build());

        savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("SQL Indexes")
                .category(QuestionCategory.SQL)
                .difficulty(QuestionDifficulty.MID)
                .isMastered(false)
                .build());

        // Bob: 1 application (should NOT affect Alice's metrics)
        applicationRepository.save(JobApplication.builder()
                .user(bob)
                .companyName("Microsoft")
                .jobRole("Developer")
                .status(ApplicationStatus.REJECTED)
                .build());

        mockMvc.perform(get("/api/dashboard/stats")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalApplications").value(4))
                .andExpect(jsonPath("$.data.applicationsByStatus.APPLIED").value(1))
                .andExpect(jsonPath("$.data.applicationsByStatus.SHORTLISTED").value(1))
                .andExpect(jsonPath("$.data.applicationsByStatus.INTERVIEW").value(1))
                .andExpect(jsonPath("$.data.applicationsByStatus.OFFERED").value(1))
                // (Interview + Offered) = 2/4 = 50%
                .andExpect(jsonPath("$.data.interviewRate").value(50))
                // Offered = 1/4 = 25%
                .andExpect(jsonPath("$.data.offerRate").value(25))
                .andExpect(jsonPath("$.data.totalResumes").value(1))
                .andExpect(jsonPath("$.data.activeResumeFileName").value("Alice_Resume_v2.pdf"))
                .andExpect(jsonPath("$.data.activeResumeVersion").value(2))
                .andExpect(jsonPath("$.data.upcomingInterviewsCount").value(1))
                .andExpect(jsonPath("$.data.upcomingInterviews", hasSize(1)))
                .andExpect(jsonPath("$.data.totalSavedQuestions").value(2))
                .andExpect(jsonPath("$.data.masteredQuestionsCount").value(1))
                .andExpect(jsonPath("$.data.questionMasteryPercentage").value(50))
                .andExpect(jsonPath("$.data.recentApplications", hasSize(4)));
    }

    @Test
    @DisplayName("Unauthenticated request returns 401 Unauthorized")
    void testUnauthenticatedFails() throws Exception {
        mockMvc.perform(get("/api/dashboard/stats"))
                .andExpect(status().isUnauthorized());
    }
}
