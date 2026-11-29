package com.jobtracker.backend;

import com.jobtracker.backend.dto.InterviewRequest;
import com.jobtracker.backend.dto.InterviewResponse;
import com.jobtracker.backend.dto.InterviewStatusUpdateRequest;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.*;
import com.jobtracker.backend.repository.InterviewRepository;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.service.InterviewService;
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

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InterviewServiceTest {

    @Mock
    private InterviewRepository interviewRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private InterviewService interviewService;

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
                .companyName("Amazon")
                .jobRole("SDE II")
                .status(ApplicationStatus.APPLIED)
                .build();

        var auth = new UsernamePasswordAuthenticationToken(testUser.getEmail(), null, Collections.emptyList());
        SecurityContextHolder.getContext().setAuthentication(auth);

        lenient().when(userRepository.findByEmail(testUser.getEmail())).thenReturn(Optional.of(testUser));
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Create interview successfully schedules interview round")
    void testCreateInterviewSuccess() {
        LocalDateTime scheduledTime = LocalDateTime.now().plusDays(3);
        InterviewRequest request = InterviewRequest.builder()
                .companyName("Amazon")
                .jobRole("SDE II")
                .interviewType(InterviewType.TECHNICAL)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(scheduledTime)
                .location("Amazon Chime")
                .interviewerNames("Dave & Sarah")
                .notes("Review distributed caches")
                .build();

        Interview saved = Interview.builder()
                .id(50L)
                .user(testUser)
                .companyName("Amazon")
                .jobRole("SDE II")
                .interviewType(InterviewType.TECHNICAL)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(scheduledTime)
                .location("Amazon Chime")
                .interviewerNames("Dave & Sarah")
                .notes("Review distributed caches")
                .build();

        when(interviewRepository.save(any(Interview.class))).thenReturn(saved);

        InterviewResponse response = interviewService.createInterview(request);

        assertNotNull(response);
        assertEquals(50L, response.getId());
        assertEquals("Amazon", response.getCompanyName());
        assertEquals(InterviewType.TECHNICAL, response.getInterviewType());
        verify(interviewRepository).save(any(Interview.class));
    }

    @Test
    @DisplayName("Create interview links application and automatically transitions application status to INTERVIEW")
    void testCreateInterviewWithApplicationSync() {
        LocalDateTime scheduledTime = LocalDateTime.now().plusDays(2);
        InterviewRequest request = InterviewRequest.builder()
                .applicationId(100L)
                .companyName("Amazon")
                .jobRole("SDE II")
                .interviewType(InterviewType.SYSTEM_DESIGN)
                .interviewDate(scheduledTime)
                .build();

        when(jobApplicationRepository.findById(100L)).thenReturn(Optional.of(testApp));

        Interview saved = Interview.builder()
                .id(51L)
                .user(testUser)
                .jobApplication(testApp)
                .companyName("Amazon")
                .jobRole("SDE II")
                .interviewType(InterviewType.SYSTEM_DESIGN)
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(scheduledTime)
                .build();

        when(interviewRepository.save(any(Interview.class))).thenReturn(saved);

        InterviewResponse response = interviewService.createInterview(request);

        assertNotNull(response);
        assertEquals(100L, response.getApplicationId());
        assertEquals(ApplicationStatus.INTERVIEW, testApp.getStatus());
        verify(jobApplicationRepository).save(testApp);
    }

    @Test
    @DisplayName("Create interview throws UnauthorizedException when linking another user's application")
    void testCreateInterviewUnauthorizedApp() {
        JobApplication bobsApp = JobApplication.builder()
                .id(101L)
                .user(otherUser)
                .build();

        when(jobApplicationRepository.findById(101L)).thenReturn(Optional.of(bobsApp));

        InterviewRequest request = InterviewRequest.builder()
                .applicationId(101L)
                .companyName("Microsoft")
                .jobRole("Software Engineer")
                .interviewDate(LocalDateTime.now().plusDays(1))
                .build();

        assertThrows(UnauthorizedException.class, () -> interviewService.createInterview(request));
        verify(interviewRepository, never()).save(any());
    }

    @Test
    @DisplayName("Get upcoming interviews filters by future dates")
    void testGetUpcomingInterviews() {
        Interview upcoming = Interview.builder()
                .id(60L)
                .user(testUser)
                .companyName("Meta")
                .jobRole("Production Engineer")
                .interviewDate(LocalDateTime.now().plusDays(5))
                .status(InterviewStatus.SCHEDULED)
                .build();

        when(interviewRepository.findByUserIdAndInterviewDateAfterOrderByInterviewDateAsc(eq(testUser.getId()), any(LocalDateTime.class)))
                .thenReturn(List.of(upcoming));

        List<InterviewResponse> results = interviewService.getInterviews(null, true);

        assertEquals(1, results.size());
        assertEquals("Meta", results.get(0).getCompanyName());
    }

    @Test
    @DisplayName("Get past interviews filters by past dates")
    void testGetPastInterviews() {
        Interview past = Interview.builder()
                .id(61L)
                .user(testUser)
                .companyName("Netflix")
                .jobRole("Senior Backend Engineer")
                .interviewDate(LocalDateTime.now().minusDays(2))
                .status(InterviewStatus.COMPLETED)
                .build();

        when(interviewRepository.findByUserIdAndInterviewDateBeforeOrderByInterviewDateDesc(eq(testUser.getId()), any(LocalDateTime.class)))
                .thenReturn(List.of(past));

        List<InterviewResponse> results = interviewService.getInterviews(null, false);

        assertEquals(1, results.size());
        assertEquals("Netflix", results.get(0).getCompanyName());
    }

    @Test
    @DisplayName("Get interview by ID with tenant isolation")
    void testGetInterviewByIdSuccess() {
        Interview interview = Interview.builder()
                .id(70L)
                .user(testUser)
                .companyName("Apple")
                .jobRole("Platform Engineer")
                .interviewDate(LocalDateTime.now().plusDays(4))
                .status(InterviewStatus.SCHEDULED)
                .build();

        when(interviewRepository.findByIdAndUserId(70L, testUser.getId())).thenReturn(Optional.of(interview));

        InterviewResponse response = interviewService.getInterviewById(70L);

        assertNotNull(response);
        assertEquals(70L, response.getId());
        assertEquals("Apple", response.getCompanyName());
    }

    @Test
    @DisplayName("Get interview by ID throws ResourceNotFoundException when not found")
    void testGetInterviewByIdNotFound() {
        when(interviewRepository.findByIdAndUserId(999L, testUser.getId())).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> interviewService.getInterviewById(999L));
    }

    @Test
    @DisplayName("Update interview status, reflections and rating")
    void testUpdateInterviewStatusSuccess() {
        Interview existing = Interview.builder()
                .id(75L)
                .user(testUser)
                .companyName("Uber")
                .jobRole("Backend Engineer")
                .status(InterviewStatus.SCHEDULED)
                .interviewDate(LocalDateTime.now().minusHours(2))
                .build();

        when(interviewRepository.findByIdAndUserId(75L, testUser.getId())).thenReturn(Optional.of(existing));
        when(interviewRepository.save(any(Interview.class))).thenAnswer(inv -> inv.getArgument(0));

        InterviewStatusUpdateRequest updateRequest = InterviewStatusUpdateRequest.builder()
                .status(InterviewStatus.COMPLETED)
                .feedback("Answered all coding questions and dynamic programming well.")
                .rating(5)
                .build();

        InterviewResponse updated = interviewService.updateInterviewStatus(75L, updateRequest);

        assertEquals(InterviewStatus.COMPLETED, updated.getStatus());
        assertEquals("Answered all coding questions and dynamic programming well.", updated.getFeedback());
        assertEquals(5, updated.getRating());
    }

    @Test
    @DisplayName("Delete interview successfully")
    void testDeleteInterviewSuccess() {
        Interview existing = Interview.builder()
                .id(80L)
                .user(testUser)
                .build();

        when(interviewRepository.findByIdAndUserId(80L, testUser.getId())).thenReturn(Optional.of(existing));

        interviewService.deleteInterview(80L);

        verify(interviewRepository).delete(existing);
    }
}
