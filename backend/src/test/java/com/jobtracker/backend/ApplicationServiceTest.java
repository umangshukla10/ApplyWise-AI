package com.jobtracker.backend;

import com.jobtracker.backend.dto.ApplicationRequest;
import com.jobtracker.backend.dto.ApplicationResponse;
import com.jobtracker.backend.dto.PagedResponse;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.ApplicationStatus;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.JobType;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.service.ApplicationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ApplicationServiceTest {

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApplicationService applicationService;

    private User currentUser;
    private User otherUser;
    private JobApplication userApplication;

    @BeforeEach
    void setUp() {
        currentUser = User.builder()
                .id(1L)
                .name("Alex Morgan")
                .email("alex@applywise.ai")
                .password("hash")
                .build();

        otherUser = User.builder()
                .id(2L)
                .name("John Doe")
                .email("john@applywise.ai")
                .password("hash")
                .build();

        userApplication = JobApplication.builder()
                .id(101L)
                .companyName("Google")
                .jobRole("Software Engineer")
                .jobDescription("Backend Java development with Spring Boot microservices")
                .location("Mountain View, CA")
                .jobType(JobType.FULL_TIME)
                .salaryRange("$150,000 - $180,000")
                .applicationDate(LocalDate.of(2026, 3, 28))
                .applicationDeadline(LocalDate.of(2026, 4, 15))
                .status(ApplicationStatus.APPLIED)
                .jobUrl("https://careers.google.com/jobs/101")
                .notes("Referral from team member")
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .user(currentUser)
                .build();

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(currentUser.getEmail(), null, List.of());
        SecurityContextHolder.getContext().setAuthentication(auth);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should retrieve all applications for the authenticated user")
    void testGetAllApplicationsForUser() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findByUserId(currentUser.getId())).thenReturn(List.of(userApplication));

        List<ApplicationResponse> results = applicationService.getAllApplications();

        assertNotNull(results);
        assertEquals(1, results.size());
        assertEquals("Google", results.get(0).getCompanyName());
        assertEquals("Software Engineer", results.get(0).getJobRole());
        assertEquals(ApplicationStatus.APPLIED, results.get(0).getStatus());
        verify(jobApplicationRepository).findByUserId(currentUser.getId());
    }

    @Test
    @DisplayName("Should search and filter applications with pagination")
    void testSearchAndFilterApplications() {
        Page<JobApplication> page = new PageImpl<>(List.of(userApplication));

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.searchAndFilter(
                eq(currentUser.getId()), eq(ApplicationStatus.APPLIED), eq(JobType.FULL_TIME), eq("Google"), any(Pageable.class)
        )).thenReturn(page);

        PagedResponse<ApplicationResponse> pagedResponse = applicationService.searchApplications(
                "Google", ApplicationStatus.APPLIED, JobType.FULL_TIME, 0, 10, "applicationDate", "DESC"
        );

        assertNotNull(pagedResponse);
        assertEquals(1, pagedResponse.getContent().size());
        assertEquals("Google", pagedResponse.getContent().get(0).getCompanyName());
        assertEquals(1, pagedResponse.getTotalElements());
    }

    @Test
    @DisplayName("Should retrieve single application by ID when owned by user")
    void testGetApplicationByIdSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(101L)).thenReturn(Optional.of(userApplication));

        ApplicationResponse response = applicationService.getApplicationById(101L);

        assertNotNull(response);
        assertEquals(101L, response.getId());
        assertEquals("Google", response.getCompanyName());
    }

    @Test
    @DisplayName("Should throw UnauthorizedException when viewing another user's application")
    void testGetApplicationByIdUnauthorized() {
        JobApplication otherApp = JobApplication.builder()
                .id(201L)
                .companyName("Apple")
                .jobRole("iOS Dev")
                .status(ApplicationStatus.APPLIED)
                .user(otherUser)
                .build();

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(201L)).thenReturn(Optional.of(otherApp));

        assertThrows(UnauthorizedException.class, () -> applicationService.getApplicationById(201L));
    }

    @Test
    @DisplayName("Should create application and populate all Phase 3 fields")
    void testCreateApplication() {
        ApplicationRequest request = ApplicationRequest.builder()
                .companyName("Amazon")
                .jobRole("Backend Developer")
                .jobDescription("Distributed systems and DynamoDB")
                .location("Seattle, WA")
                .jobType(JobType.FULL_TIME)
                .salaryRange("$140,000 - $170,000")
                .applicationDate(LocalDate.of(2026, 3, 30))
                .status(ApplicationStatus.APPLIED)
                .notes("Applied via careers portal")
                .build();

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.save(any(JobApplication.class))).thenAnswer(invocation -> {
            JobApplication app = invocation.getArgument(0);
            app.setId(102L);
            return app;
        });

        ApplicationResponse response = applicationService.createApplication(request);

        assertNotNull(response);
        assertEquals(102L, response.getId());
        assertEquals("Amazon", response.getCompanyName());
        assertEquals("Backend Developer", response.getJobRole());
        assertEquals(ApplicationStatus.APPLIED, response.getStatus());
        verify(jobApplicationRepository).save(any(JobApplication.class));
    }

    @Test
    @DisplayName("Should throw BadRequestException if company name is missing when creating application")
    void testCreateApplicationMissingCompanyName() {
        ApplicationRequest request = ApplicationRequest.builder()
                .jobRole("Developer")
                .build();

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        assertThrows(BadRequestException.class, () -> applicationService.createApplication(request));
    }

    @Test
    @DisplayName("Should update application when owned by the current user")
    void testUpdateApplicationSuccess() {
        ApplicationRequest updateRequest = ApplicationRequest.builder()
                .companyName("Google")
                .jobRole("Senior Software Engineer")
                .status(ApplicationStatus.INTERVIEW)
                .applicationDate(LocalDate.of(2026, 4, 1))
                .notes("Technical round scheduled")
                .build();

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(101L)).thenReturn(Optional.of(userApplication));
        when(jobApplicationRepository.save(any(JobApplication.class))).thenReturn(userApplication);

        ApplicationResponse response = applicationService.updateApplication(101L, updateRequest);

        assertNotNull(response);
        assertEquals("Senior Software Engineer", response.getJobRole());
        assertEquals(ApplicationStatus.INTERVIEW, response.getStatus());
        verify(jobApplicationRepository).save(userApplication);
    }

    @Test
    @DisplayName("Should update status only via updateStatus method")
    void testUpdateStatusSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(101L)).thenReturn(Optional.of(userApplication));
        when(jobApplicationRepository.save(any(JobApplication.class))).thenReturn(userApplication);

        ApplicationResponse response = applicationService.updateStatus(101L, ApplicationStatus.OFFERED);

        assertNotNull(response);
        assertEquals(ApplicationStatus.OFFERED, response.getStatus());
        verify(jobApplicationRepository).save(userApplication);
    }

    @Test
    @DisplayName("Should throw UnauthorizedException when modifying application owned by another user")
    void testUpdateApplicationUnauthorized() {
        JobApplication otherApp = JobApplication.builder()
                .id(201L)
                .companyName("Meta")
                .jobRole("Data Engineer")
                .status(ApplicationStatus.APPLIED)
                .user(otherUser)
                .build();

        ApplicationRequest updateRequest = ApplicationRequest.builder()
                .companyName("Meta")
                .jobRole("Lead Data Engineer")
                .build();

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(201L)).thenReturn(Optional.of(otherApp));

        assertThrows(UnauthorizedException.class, () -> applicationService.updateApplication(201L, updateRequest));
        verify(jobApplicationRepository, never()).save(otherApp);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when application does not exist during update")
    void testUpdateApplicationNotFound() {
        ApplicationRequest updateRequest = ApplicationRequest.builder()
                .companyName("Google")
                .jobRole("Dev")
                .build();

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> applicationService.updateApplication(999L, updateRequest));
    }

    @Test
    @DisplayName("Should successfully delete application owned by current user")
    void testDeleteApplicationSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(101L)).thenReturn(Optional.of(userApplication));

        applicationService.deleteApplication(101L);

        verify(jobApplicationRepository).delete(userApplication);
    }

    @Test
    @DisplayName("Should throw UnauthorizedException when deleting application owned by another user")
    void testDeleteApplicationUnauthorized() {
        JobApplication otherApp = JobApplication.builder()
                .id(202L)
                .companyName("Netflix")
                .jobRole("Fullstack")
                .status(ApplicationStatus.APPLIED)
                .user(otherUser)
                .build();

        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(202L)).thenReturn(Optional.of(otherApp));

        assertThrows(UnauthorizedException.class, () -> applicationService.deleteApplication(202L));
        verify(jobApplicationRepository, never()).delete(otherApp);
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException when deleting non-existent application")
    void testDeleteApplicationNotFound() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(jobApplicationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> applicationService.deleteApplication(999L));
    }
}
