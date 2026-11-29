package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.*;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.*;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.SavedQuestionRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.service.InterviewPrepService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewPrepServiceTest {

    @Mock
    private SavedQuestionRepository savedQuestionRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ObjectMapper objectMapper;

    @InjectMocks
    private InterviewPrepService interviewPrepService;

    private User testUser;
    private User otherUser;
    private JobApplication testApp;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .name("Alice")
                .email("alice@applywise.ai")
                .password("encoded_pass")
                .build();

        otherUser = User.builder()
                .id(2L)
                .name("Bob")
                .email("bob@applywise.ai")
                .password("encoded_pass")
                .build();

        testApp = JobApplication.builder()
                .id(100L)
                .user(testUser)
                .companyName("Stripe")
                .jobRole("Senior Backend Engineer")
                .jobDescription("Java, Spring Boot, distributed systems")
                .status(ApplicationStatus.INTERVIEW)
                .build();

        var auth = new UsernamePasswordAuthenticationToken(testUser.getEmail(), null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);

        lenient().when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
        ReflectionTestUtils.setField(interviewPrepService, "apiKey", "");
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Generate questions returns curated fallback when Gemini API key is unconfigured")
    void testGenerateQuestionsFallbackBank() {
        QuestionGenerateRequest request = QuestionGenerateRequest.builder()
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.MID)
                .count(3)
                .build();

        when(savedQuestionRepository.findByUserIdOrderByCreatedAtDesc(testUser.getId())).thenReturn(Collections.emptyList());

        List<QuestionDto> questions = interviewPrepService.generateQuestions(request);

        assertNotNull(questions);
        assertFalse(questions.isEmpty());
        assertTrue(questions.size() <= 3);
        assertEquals(QuestionCategory.JAVA, questions.get(0).getCategory());
        assertFalse(questions.get(0).isBookmarked());
    }

    @Test
    @DisplayName("Generate questions with Application Context fetches job details")
    void testGenerateQuestionsWithAppContext() {
        QuestionGenerateRequest request = QuestionGenerateRequest.builder()
                .applicationId(100L)
                .category(QuestionCategory.SPRING_BOOT)
                .difficulty(QuestionDifficulty.SENIOR)
                .count(2)
                .build();

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(testApp));
        when(savedQuestionRepository.findByUserIdOrderByCreatedAtDesc(testUser.getId())).thenReturn(Collections.emptyList());

        List<QuestionDto> questions = interviewPrepService.generateQuestions(request);

        assertNotNull(questions);
        assertFalse(questions.isEmpty());
        assertEquals(QuestionCategory.SPRING_BOOT, questions.get(0).getCategory());
    }

    @Test
    @DisplayName("Generate questions throws UnauthorizedException when application belongs to another user")
    void testGenerateQuestionsUnauthorizedApp() {
        JobApplication bobsApp = JobApplication.builder()
                .id(101L)
                .user(otherUser)
                .companyName("Google")
                .jobRole("SRE")
                .build();

        when(jobApplicationRepository.findById(101L)).thenReturn(Optional.of(bobsApp));

        QuestionGenerateRequest request = QuestionGenerateRequest.builder()
                .applicationId(101L)
                .category(QuestionCategory.SYSTEM_DESIGN)
                .build();

        assertThrows(UnauthorizedException.class, () -> interviewPrepService.generateQuestions(request));
    }

    @Test
    @DisplayName("Save question bookmarks a question successfully")
    void testSaveQuestionSuccess() {
        QuestionSaveRequest request = QuestionSaveRequest.builder()
                .question("Explain the Java Memory Model and happens-before relationship.")
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.SENIOR)
                .expectedKeyPoints(List.of("Volatile semantics", "Reordering", "Memory barriers"))
                .sampleAnswer("JMM defines how threads interact through memory...")
                .explanation("Crucial for thread safety.")
                .userNotes("Review before Google interview")
                .build();

        SavedQuestion savedMock = SavedQuestion.builder()
                .id(10L)
                .user(testUser)
                .question(request.getQuestion())
                .category(request.getCategory())
                .difficulty(request.getDifficulty())
                .expectedKeyPoints("Volatile semantics\nReordering\nMemory barriers")
                .sampleAnswer(request.getSampleAnswer())
                .explanation(request.getExplanation())
                .userNotes(request.getUserNotes())
                .isBookmarked(true)
                .isMastered(false)
                .build();

        when(savedQuestionRepository.save(any(SavedQuestion.class))).thenReturn(savedMock);

        QuestionDto result = interviewPrepService.saveQuestion(request);

        assertNotNull(result);
        assertEquals(10L, result.getId());
        assertTrue(result.isBookmarked());
        assertFalse(result.isMastered());
        assertEquals("Review before Google interview", result.getUserNotes());
        assertEquals(3, result.getExpectedKeyPoints().size());
        verify(savedQuestionRepository).save(any(SavedQuestion.class));
    }

    @Test
    @DisplayName("Save question throws UnauthorizedException when linking another user's application")
    void testSaveQuestionUnauthorizedApplication() {
        JobApplication bobsApp = JobApplication.builder()
                .id(101L)
                .user(otherUser)
                .build();

        when(jobApplicationRepository.findById(101L)).thenReturn(Optional.of(bobsApp));

        QuestionSaveRequest request = QuestionSaveRequest.builder()
                .applicationId(101L)
                .question("What is Spring Bean lifecycle?")
                .category(QuestionCategory.SPRING_BOOT)
                .difficulty(QuestionDifficulty.MID)
                .build();

        assertThrows(UnauthorizedException.class, () -> interviewPrepService.saveQuestion(request));
        verify(savedQuestionRepository, never()).save(any());
    }

    @Test
    @DisplayName("Get saved questions by category")
    void testGetSavedQuestionsByCategory() {
        SavedQuestion q = SavedQuestion.builder()
                .id(1L)
                .user(testUser)
                .question("Explain Spring Bean scopes")
                .category(QuestionCategory.SPRING_BOOT)
                .difficulty(QuestionDifficulty.MID)
                .build();

        when(savedQuestionRepository.findByUserIdAndCategoryOrderByCreatedAtDesc(testUser.getId(), QuestionCategory.SPRING_BOOT))
                .thenReturn(List.of(q));

        List<QuestionDto> results = interviewPrepService.getSavedQuestions(QuestionCategory.SPRING_BOOT, null, null);

        assertEquals(1, results.size());
        assertEquals(QuestionCategory.SPRING_BOOT, results.get(0).getCategory());
    }

    @Test
    @DisplayName("Update saved question mastery and user notes")
    void testUpdateSavedQuestionSuccess() {
        SavedQuestion existing = SavedQuestion.builder()
                .id(5L)
                .user(testUser)
                .question("Explain ACID properties in SQL")
                .category(QuestionCategory.SQL)
                .difficulty(QuestionDifficulty.JUNIOR)
                .isMastered(false)
                .isBookmarked(true)
                .userNotes("Need more practice")
                .build();

        when(savedQuestionRepository.findByIdAndUserId(5L, testUser.getId())).thenReturn(Optional.of(existing));
        when(savedQuestionRepository.save(any(SavedQuestion.class))).thenAnswer(invocation -> invocation.getArgument(0));

        QuestionUpdateRequest updateRequest = QuestionUpdateRequest.builder()
                .isMastered(true)
                .userNotes("Mastered on 2026-11-26")
                .build();

        QuestionDto updated = interviewPrepService.updateSavedQuestion(5L, updateRequest);

        assertTrue(updated.isMastered());
        assertEquals("Mastered on 2026-11-26", updated.getUserNotes());
    }

    @Test
    @DisplayName("Update saved question throws ResourceNotFoundException if question not found")
    void testUpdateSavedQuestionNotFound() {
        when(savedQuestionRepository.findByIdAndUserId(999L, testUser.getId())).thenReturn(Optional.empty());

        QuestionUpdateRequest updateRequest = QuestionUpdateRequest.builder().isMastered(true).build();

        assertThrows(ResourceNotFoundException.class, () -> interviewPrepService.updateSavedQuestion(999L, updateRequest));
    }

    @Test
    @DisplayName("Delete saved question successfully")
    void testDeleteSavedQuestionSuccess() {
        SavedQuestion existing = SavedQuestion.builder()
                .id(8L)
                .user(testUser)
                .build();

        when(savedQuestionRepository.findByIdAndUserId(8L, testUser.getId())).thenReturn(Optional.of(existing));

        interviewPrepService.deleteSavedQuestion(8L);

        verify(savedQuestionRepository).delete(existing);
    }

    @Test
    @DisplayName("Get study statistics calculates metrics correctly")
    void testGetStudyStats() {
        when(savedQuestionRepository.countByUserId(testUser.getId())).thenReturn(10L);
        when(savedQuestionRepository.countByUserIdAndIsMasteredTrue(testUser.getId())).thenReturn(7L);

        StudyStatsDto stats = interviewPrepService.getStudyStats();

        assertNotNull(stats);
        assertEquals(10L, stats.getTotalSaved());
        assertEquals(7L, stats.getMasteredCount());
        assertEquals(3L, stats.getNeedsPracticeCount());
        assertEquals(70, stats.getMasteryPercentage());
    }
}
