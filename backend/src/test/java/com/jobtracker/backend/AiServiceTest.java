package com.jobtracker.backend;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.ResumeMatchRequest;
import com.jobtracker.backend.dto.ResumeMatchResponse;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.Resume;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.ResumeRepository;
import com.jobtracker.backend.repository.UserRepository;
import com.jobtracker.backend.service.AiService;
import com.jobtracker.backend.service.SkillMatchingService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiServiceTest {

    @Mock
    private RestClient restClient;

    @Mock
    private RestClient.RequestBodyUriSpec requestBodyUriSpec;

    @Mock
    private RestClient.RequestBodySpec requestBodySpec;

    @Mock
    private RestClient.ResponseSpec responseSpec;

    @Spy
    private SkillMatchingService skillMatchingService = new SkillMatchingService();

    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @Mock
    private ResumeRepository resumeRepository;

    @Mock
    private JobApplicationRepository jobApplicationRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private AiService aiService;

    private User currentUser;

    @BeforeEach
    void setUp() {
        currentUser = User.builder()
                .id(1L)
                .name("Alex Morgan")
                .email("alex@applywise.ai")
                .password("encoded")
                .build();

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(currentUser.getEmail(), null, List.of())
        );

        ReflectionTestUtils.setField(aiService, "apiKey", "test-valid-api-key");
        ReflectionTestUtils.setField(aiService, "apiUrl", "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent");
        ReflectionTestUtils.setField(aiService, "timeoutMillis", 5000);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    @DisplayName("Should parse valid Gemini response structure and return clean advice text")
    void testParseGeminiResponseSuccess() {
        Map<String, Object> validResponse = Map.of(
                "candidates", List.of(
                        Map.of("content", Map.of(
                                "parts", List.of(
                                        Map.of("text", "1. Highlight your Spring Boot REST APIs.\n2. Quantify results.")
                                )
                        ))
                )
        );

        String result = aiService.parseGeminiResponse(validResponse);
        assertNotNull(result);
        assertTrue(result.contains("Highlight your Spring Boot"));
    }

    @Test
    @DisplayName("Should throw BadRequestException when Gemini response is null or has empty candidates")
    void testParseGeminiResponseEmpty() {
        assertThrows(BadRequestException.class, () -> aiService.parseGeminiResponse(null));

        Map<String, Object> emptyCandidates = Map.of("candidates", List.of());
        BadRequestException ex = assertThrows(BadRequestException.class, () -> aiService.parseGeminiResponse(emptyCandidates));
        assertTrue(ex.getMessage().contains("No recommendations"));
    }

    @Test
    @DisplayName("Should throw BadRequestException when Gemini response was blocked by safety filters")
    void testParseGeminiResponseSafetyBlocked() {
        Map<String, Object> safetyResponse = Map.of(
                "candidates", List.of(
                        Map.of(
                                "finishReason", "SAFETY",
                                "content", Map.of("parts", List.of(Map.of("text", "")))
                        )
                )
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> aiService.parseGeminiResponse(safetyResponse));
        assertTrue(ex.getMessage().contains("safety policies"));
    }

    @Test
    @DisplayName("Should throw BadRequestException when Gemini response is missing content or parts")
    void testParseGeminiResponseMalformed() {
        Map<String, Object> malformedResponse = Map.of(
                "candidates", List.of(
                        Map.of("index", 0)
                )
        );

        assertThrows(BadRequestException.class, () -> aiService.parseGeminiResponse(malformedResponse));
    }

    @Test
    @DisplayName("Should reject blank job description before calling Gemini API")
    void testGetResumeTipsEmptyInput() {
        assertThrows(BadRequestException.class, () -> aiService.getResumeTips(""));
        assertThrows(BadRequestException.class, () -> aiService.getResumeTips("   "));
        assertThrows(BadRequestException.class, () -> aiService.getResumeTips(null));
    }

    @Test
    @DisplayName("Should throw BadRequestException when API key is missing or unconfigured for tips")
    void testGetResumeTipsMissingKey() {
        ReflectionTestUtils.setField(aiService, "apiKey", "");
        BadRequestException ex = assertThrows(BadRequestException.class, () -> aiService.getResumeTips("Looking for Java Dev"));
        assertTrue(ex.getMessage().contains("GEMINI_API_KEY"));
    }

    @Test
    @DisplayName("Should gracefully handle rate limit HTTP 429 errors from Gemini API")
    void testGetResumeTipsRateLimit() {
        aiService.setRestClient(restClient);

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(MediaType.APPLICATION_JSON)).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenThrow(
                new RestClientResponseException("Too Many Requests", HttpStatusCode.valueOf(429), "Too Many Requests", null, null, null)
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () -> aiService.getResumeTips("Java Spring Boot Developer"));
        assertTrue(ex.getMessage().contains("rate limit"));
    }

    @Test
    @DisplayName("Should gracefully handle network and request timeouts from Gemini API")
    void testGetResumeTipsTimeout() {
        aiService.setRestClient(restClient);

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(MediaType.APPLICATION_JSON)).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenThrow(new ResourceAccessException("Connection timed out"));

        BadRequestException ex = assertThrows(BadRequestException.class, () -> aiService.getResumeTips("Java Spring Boot Developer"));
        assertTrue(ex.getMessage().contains("timed out"));
    }

    // ==========================================
    // Phase 5 Feature C: AI Resume Matcher Tests
    // ==========================================

    @Test
    @DisplayName("Should execute dual-engine match successfully with structured Gemini JSON")
    void testMatchResumeWithGeminiSuccess() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        Resume activeResume = Resume.builder()
                .id(1L)
                .user(currentUser)
                .fileName("Alex_Morgan_Resume.pdf")
                .storedFileName("uuid.pdf")
                .fileType("application/pdf")
                .fileSize(1200L)
                .storagePath("/tmp/uuid.pdf")
                .extractedText("Experienced Java Software Engineer building Spring Boot microservices, PostgreSQL, and Docker.")
                .version(1)
                .isActive(true)
                .createdAt(LocalDateTime.now())
                .updatedAt(LocalDateTime.now())
                .build();

        when(resumeRepository.findByUserIdAndIsActiveTrue(currentUser.getId())).thenReturn(Optional.of(activeResume));

        aiService.setRestClient(restClient);

        String geminiJson = """
                ```json
                {
                  "semanticScore": 85,
                  "relevantExperience": "Strong enterprise Java background aligning with senior architectural requirements.",
                  "additionalMatchedSkills": ["Microservices"],
                  "criticalMissingSkills": ["Kubernetes"],
                  "improvementSuggestions": [
                    "Highlight container orchestration exposure with Kubernetes.",
                    "Include metrics for throughput improvements."
                  ]
                }
                ```
                """;

        Map<String, Object> mockGeminiResponse = Map.of(
                "candidates", List.of(
                        Map.of("content", Map.of(
                                "parts", List.of(
                                        Map.of("text", geminiJson)
                                )
                        ))
                )
        );

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(MediaType.APPLICATION_JSON)).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(Map.class)).thenReturn(mockGeminiResponse);

        ResumeMatchRequest request = ResumeMatchRequest.builder()
                .jobDescription("Seeking Senior Java Developer skilled in Spring Boot, PostgreSQL, Docker, and Kubernetes.")
                .build();

        ResumeMatchResponse response = aiService.matchResume(request);

        assertNotNull(response);
        assertTrue(response.isAiAssisted());
        assertTrue(response.getMatchPercentage() > 0);
        assertTrue(response.getMatchedSkills().contains("Java"));
        assertTrue(response.getMatchedSkills().contains("Spring Boot"));
        assertTrue(response.getMissingSkills().contains("Kubernetes"));
        assertFalse(response.getImprovementSuggestions().isEmpty());
        assertNotNull(response.getRelevantExperience());
        assertNotNull(response.getDisclaimer());
    }

    @Test
    @DisplayName("Should gracefully fall back to algorithmic engine when Gemini API key is missing")
    void testMatchResumeFallbackWhenKeyMissing() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        Resume activeResume = Resume.builder()
                .id(2L)
                .user(currentUser)
                .fileName("Alex_Morgan_Resume.pdf")
                .storedFileName("uuid2.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath("/tmp/uuid2.pdf")
                .extractedText("Java and Spring Boot developer.")
                .version(1)
                .isActive(true)
                .build();

        when(resumeRepository.findByUserIdAndIsActiveTrue(currentUser.getId())).thenReturn(Optional.of(activeResume));

        ReflectionTestUtils.setField(aiService, "apiKey", "");

        ResumeMatchRequest request = ResumeMatchRequest.builder()
                .jobDescription("Java, Spring Boot, AWS, Docker required.")
                .build();

        ResumeMatchResponse response = aiService.matchResume(request);

        assertNotNull(response);
        assertFalse(response.isAiAssisted(), "Should mark aiAssisted as false in fallback");
        assertEquals(50, response.getAlgorithmicScore()); // 2 out of 4 skills matched = 50%
        assertEquals(50, response.getMatchPercentage());
        assertTrue(response.getMatchedSkills().contains("Java"));
        assertTrue(response.getMatchedSkills().contains("Spring Boot"));
        assertTrue(response.getMissingSkills().contains("AWS"));
        assertTrue(response.getMissingSkills().contains("Docker"));
    }

    @Test
    @DisplayName("Should gracefully fall back to algorithmic match when Gemini API throws 429 rate limit")
    void testMatchResumeFallbackOnApiError() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));

        Resume activeResume = Resume.builder()
                .id(3L)
                .user(currentUser)
                .fileName("Alex_Morgan_Resume.pdf")
                .storedFileName("uuid3.pdf")
                .fileType("application/pdf")
                .fileSize(1000L)
                .storagePath("/tmp/uuid3.pdf")
                .extractedText("Java and PostgreSQL developer.")
                .version(1)
                .isActive(true)
                .build();

        when(resumeRepository.findByUserIdAndIsActiveTrue(currentUser.getId())).thenReturn(Optional.of(activeResume));

        aiService.setRestClient(restClient);

        when(restClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.contentType(MediaType.APPLICATION_JSON)).thenReturn(requestBodySpec);
        when(requestBodySpec.header(anyString(), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.body(any(Object.class))).thenReturn(requestBodySpec);
        when(requestBodySpec.retrieve()).thenThrow(
                new RestClientResponseException("Rate Limit", HttpStatusCode.valueOf(429), "Too Many Requests", null, null, null)
        );

        ResumeMatchRequest request = ResumeMatchRequest.builder()
                .jobDescription("Java, PostgreSQL, Redis.")
                .build();

        ResumeMatchResponse response = aiService.matchResume(request);

        assertNotNull(response);
        assertFalse(response.isAiAssisted());
        assertTrue(response.getMatchedSkills().contains("Java"));
        assertTrue(response.getMatchedSkills().contains("PostgreSQL"));
        assertTrue(response.getMissingSkills().contains("Redis"));
    }

    @Test
    @DisplayName("Should throw BadRequestException when user has no active resume")
    void testMatchResumeNoActiveResumeThrowsBadRequest() {
        when(userRepository.findByEmail(currentUser.getEmail())).thenReturn(Optional.of(currentUser));
        when(resumeRepository.findByUserIdAndIsActiveTrue(currentUser.getId())).thenReturn(Optional.empty());

        ResumeMatchRequest request = ResumeMatchRequest.builder()
                .jobDescription("Java Developer")
                .build();

        assertThrows(BadRequestException.class, () -> aiService.matchResume(request));
    }
}
