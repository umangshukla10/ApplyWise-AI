package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.QuestionGenerateRequest;
import com.jobtracker.backend.dto.QuestionSaveRequest;
import com.jobtracker.backend.dto.QuestionUpdateRequest;
import com.jobtracker.backend.model.*;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.ResumeRepository;
import com.jobtracker.backend.repository.SavedQuestionRepository;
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

import java.util.List;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InterviewPrepControllerIntegrationTest {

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
    private com.jobtracker.backend.repository.InterviewRepository interviewRepository;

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
    @DisplayName("POST /api/interview-prep/generate returns generated questions")
    void testGenerateQuestionsSuccess() throws Exception {
        QuestionGenerateRequest request = QuestionGenerateRequest.builder()
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.MID)
                .count(3)
                .build();

        mockMvc.perform(post("/api/interview-prep/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].category").value("JAVA"));
    }

    @Test
    @DisplayName("POST /api/interview-prep/questions bookmarks a question")
    void testSaveQuestionSuccess() throws Exception {
        QuestionSaveRequest request = QuestionSaveRequest.builder()
                .question("How does HashMap work in Java?")
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.MID)
                .expectedKeyPoints(List.of("Hash code calculation", "Buckets / Array", "Treeify threshold 8"))
                .sampleAnswer("HashMap uses array of Node buckets...")
                .explanation("Fundamental data structure question.")
                .userNotes("Must review treeify")
                .build();

        mockMvc.perform(post("/api/interview-prep/questions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.question").value("How does HashMap work in Java?"))
                .andExpect(jsonPath("$.data.bookmarked").value(true))
                .andExpect(jsonPath("$.data.mastered").value(false));
    }

    @Test
    @DisplayName("GET /api/interview-prep/questions returns user's saved questions")
    void testGetSavedQuestionsSuccess() throws Exception {
        savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("Explain @Transactional in Spring")
                .category(QuestionCategory.SPRING_BOOT)
                .difficulty(QuestionDifficulty.SENIOR)
                .isBookmarked(true)
                .isMastered(false)
                .build());

        mockMvc.perform(get("/api/interview-prep/questions")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].question").value("Explain @Transactional in Spring"));
    }

    @Test
    @DisplayName("PATCH /api/interview-prep/questions/{id} updates question mastery")
    void testUpdateSavedQuestionSuccess() throws Exception {
        SavedQuestion saved = savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("What is an Index in SQL?")
                .category(QuestionCategory.SQL)
                .difficulty(QuestionDifficulty.JUNIOR)
                .isBookmarked(true)
                .isMastered(false)
                .build());

        QuestionUpdateRequest updateRequest = QuestionUpdateRequest.builder()
                .isMastered(true)
                .userNotes("Fully mastered B-Tree indexing concepts")
                .build();

        mockMvc.perform(patch("/api/interview-prep/questions/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest))
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.mastered").value(true))
                .andExpect(jsonPath("$.data.userNotes").value("Fully mastered B-Tree indexing concepts"));
    }

    @Test
    @DisplayName("DELETE /api/interview-prep/questions/{id} deletes saved question")
    void testDeleteSavedQuestionSuccess() throws Exception {
        SavedQuestion saved = savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("Temporary question")
                .category(QuestionCategory.BEHAVIORAL)
                .difficulty(QuestionDifficulty.MID)
                .build());

        mockMvc.perform(delete("/api/interview-prep/questions/" + saved.getId())
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }

    @Test
    @DisplayName("GET /api/interview-prep/stats returns study statistics")
    void testGetStudyStatsSuccess() throws Exception {
        savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("Q1")
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.MID)
                .isMastered(true)
                .build());

        savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("Q2")
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.MID)
                .isMastered(false)
                .build());

        mockMvc.perform(get("/api/interview-prep/stats")
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.totalSaved").value(2))
                .andExpect(jsonPath("$.data.masteredCount").value(1))
                .andExpect(jsonPath("$.data.needsPracticeCount").value(1))
                .andExpect(jsonPath("$.data.masteryPercentage").value(50));
    }

    @Test
    @DisplayName("Tenant isolation: Bob cannot access or modify Alice's saved question")
    void testTenantIsolation() throws Exception {
        SavedQuestion aliceQuestion = savedQuestionRepository.save(SavedQuestion.builder()
                .user(alice)
                .question("Alice's private question")
                .category(QuestionCategory.SYSTEM_DESIGN)
                .difficulty(QuestionDifficulty.SENIOR)
                .build());

        // Bob tries to update Alice's question
        QuestionUpdateRequest updateRequest = QuestionUpdateRequest.builder().isMastered(true).build();
        mockMvc.perform(patch("/api/interview-prep/questions/" + aliceQuestion.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updateRequest))
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());

        // Bob tries to delete Alice's question
        mockMvc.perform(delete("/api/interview-prep/questions/" + aliceQuestion.getId())
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Unauthenticated request returns 401 Unauthorized")
    void testUnauthenticatedFails() throws Exception {
        mockMvc.perform(get("/api/interview-prep/stats"))
                .andExpect(status().isUnauthorized());
    }
}
