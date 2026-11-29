package com.jobtracker.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.ResumeMatchRequest;
import com.jobtracker.backend.dto.ResumeMatchResponse;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.JobApplication;
import com.jobtracker.backend.model.Resume;
import com.jobtracker.backend.model.User;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.ResumeRepository;
import com.jobtracker.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.util.*;

/**
 * Service orchestrating Gemini AI integration with deterministic Java skill matching.
 * Provides resume tailoring tips and dual-engine semantic resume matching.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiService {

    private final SkillMatchingService skillMatchingService;
    private final ResumeRepository resumeRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key:}")
    private String apiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent}")
    private String apiUrl;

    @Value("${gemini.api.timeout:10000}")
    private int timeoutMillis;

    private RestClient restClient;

    public void setRestClient(RestClient restClient) {
        this.restClient = restClient;
    }

    private synchronized RestClient getRestClient() {
        if (this.restClient == null) {
            SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
            requestFactory.setConnectTimeout(timeoutMillis);
            requestFactory.setReadTimeout(timeoutMillis);
            this.restClient = RestClient.builder()
                    .requestFactory(requestFactory)
                    .build();
        }
        return this.restClient;
    }

    private User getCurrentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getName())) {
            throw new UnauthorizedException("User is not authenticated");
        }
        String email = auth.getName();
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + email));
    }

    /**
     * Backward-compatible resume tips generator based on raw job description text.
     */
    public String getResumeTips(String jobDescription) {
        if (jobDescription == null || jobDescription.trim().isEmpty()) {
            throw new BadRequestException("Job description must not be blank");
        }

        if (apiKey == null || apiKey.trim().isEmpty() || "your-gemini-api-key-here".equalsIgnoreCase(apiKey.trim())) {
            log.warn("Gemini API key is not configured");
            throw new BadRequestException("AI service is not configured. Please set the GEMINI_API_KEY environment variable.");
        }

        String prompt = """
                You are a professional resume advisor.
                Based on the following job description, give 5 specific and practical resume tips
                to help a candidate tailor their resume for this role.
                Be concise and direct. Use numbered points.

                Job Description:
                """ + jobDescription.trim();

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        String targetUrl = apiUrl;
        if (!targetUrl.contains("key=")) {
            targetUrl = targetUrl + (targetUrl.contains("?") ? "&" : "?") + "key=" + apiKey;
        }

        Map<?, ?> response;
        try {
            response = getRestClient().post()
                    .uri(targetUrl)
                    .contentType(MediaType.APPLICATION_JSON)
                    .header("x-goog-api-key", apiKey)
                    .body(requestBody)
                    .retrieve()
                    .body(Map.class);
        } catch (RestClientResponseException ex) {
            int statusCode = ex.getStatusCode().value();
            log.error("Gemini API returned HTTP status {}: {}", statusCode, ex.getStatusText());
            if (statusCode == 429) {
                throw new BadRequestException("The AI service rate limit was exceeded. Please wait a moment before trying again.");
            } else if (statusCode >= 400 && statusCode < 500) {
                throw new BadRequestException("The AI provider rejected the request. Please check the job description and try again.");
            } else {
                throw new BadRequestException("The AI provider is currently unavailable. Please try again later.");
            }
        } catch (ResourceAccessException ex) {
            log.error("Gemini API request timed out: {}", ex.getMessage());
            throw new BadRequestException("The AI service timed out while generating tips. Please try again.");
        } catch (Exception ex) {
            log.error("Unexpected error contacting Gemini API: {}", ex.getMessage());
            throw new BadRequestException("Failed to generate resume tips: " + ex.getMessage());
        }

        return parseGeminiResponse(response);
    }

    /**
     * Feature C: Dual-Engine AI Resume Matcher.
     * Combines deterministic Java keyword matching with Gemini semantic depth and tailored recommendations.
     */
    public ResumeMatchResponse matchResume(ResumeMatchRequest request) {
        User user = getCurrentUser();

        // 1. Resolve Resume Text & Title
        String resumeText;
        String resumeTitle;

        if (request.getResumeText() != null && !request.getResumeText().isBlank()) {
            resumeText = request.getResumeText().trim();
            resumeTitle = "Custom Provided Resume";
        } else if (request.getResumeId() != null) {
            Resume resume = resumeRepository.findByIdAndUserId(request.getResumeId(), user.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resume not found with id: " + request.getResumeId()));
            resumeText = resume.getExtractedText();
            resumeTitle = resume.getFileName() + " (v" + resume.getVersion() + ")";
        } else {
            Resume activeResume = resumeRepository.findByUserIdAndIsActiveTrue(user.getId())
                    .orElseThrow(() -> new BadRequestException("No active resume found. Please upload or activate a resume first."));
            resumeText = activeResume.getExtractedText();
            resumeTitle = activeResume.getFileName() + " (v" + activeResume.getVersion() + " - Active)";
        }

        if (resumeText == null || resumeText.isBlank()) {
            throw new BadRequestException("The selected resume contains no extractable text. Please upload a readable PDF resume.");
        }

        // 2. Resolve Job Description, Company Name & Role
        String jobDescription;
        String companyName = "Target Company";
        String jobRole = "Target Position";

        if (request.getApplicationId() != null) {
            JobApplication app = jobApplicationRepository.findById(request.getApplicationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job application not found with id: " + request.getApplicationId()));
            if (!app.getUser().getId().equals(user.getId())) {
                throw new UnauthorizedException("You are not authorized to access this job application");
            }
            jobDescription = app.getJobDescription();
            if (app.getCompanyName() != null && !app.getCompanyName().isBlank()) {
                companyName = app.getCompanyName();
            }
            if (app.getJobRole() != null && !app.getJobRole().isBlank()) {
                jobRole = app.getJobRole();
            }
        } else if (request.getJobDescription() != null && !request.getJobDescription().isBlank()) {
            jobDescription = request.getJobDescription().trim();
        } else {
            throw new BadRequestException("A job description or application ID must be provided for matching.");
        }

        if (jobDescription == null || jobDescription.isBlank()) {
            throw new BadRequestException("Job description must not be blank.");
        }

        // 3. Engine 1: Transparent Java Algorithmic Matching
        SkillMatchingService.SkillMatchResult algoResult = skillMatchingService.calculateMatch(resumeText, jobDescription);
        int algorithmicScore = algoResult.getMatchPercentage();
        Set<String> matchedSkills = new TreeSet<>(algoResult.getMatchedSkills());
        Set<String> missingSkills = new TreeSet<>(algoResult.getMissingSkills());

        // 4. Engine 2: Check Gemini AI availability
        if (apiKey == null || apiKey.trim().isEmpty() || "your-gemini-api-key-here".equalsIgnoreCase(apiKey.trim())) {
            log.info("Gemini API key is not configured; delivering transparent Java algorithmic match result.");
            return buildAlgorithmicFallbackResponse(
                    algorithmicScore, matchedSkills, missingSkills, resumeTitle, companyName, jobRole,
                    "Algorithmic keyword matching calculated via Java engine. (AI semantic engine unconfigured)."
            );
        }

        // 5. Query Gemini AI for Semantic Analysis
        try {
            return callGeminiForMatch(resumeText, jobDescription, algoResult, resumeTitle, companyName, jobRole);
        } catch (Exception ex) {
            log.warn("Gemini semantic analysis failed ({}). Gracefully falling back to deterministic algorithmic matching.", ex.getMessage());
            return buildAlgorithmicFallbackResponse(
                    algorithmicScore, matchedSkills, missingSkills, resumeTitle, companyName, jobRole,
                    "Semantic AI temporarily unavailable. Algorithmic keyword baseline provided."
            );
        }
    }

    private ResumeMatchResponse callGeminiForMatch(
            String resumeText,
            String jobDescription,
            SkillMatchingService.SkillMatchResult algoResult,
            String resumeTitle,
            String companyName,
            String jobRole
    ) {
        String prompt = buildMatchingPrompt(resumeText, jobDescription, algoResult, companyName, jobRole);

        Map<String, Object> requestBody = Map.of(
                "contents", List.of(
                        Map.of("parts", List.of(
                                Map.of("text", prompt)
                        ))
                )
        );

        String targetUrl = apiUrl;
        if (!targetUrl.contains("key=")) {
            targetUrl = targetUrl + (targetUrl.contains("?") ? "&" : "?") + "key=" + apiKey;
        }

        Map<?, ?> response = getRestClient().post()
                .uri(targetUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .header("x-goog-api-key", apiKey)
                .body(requestBody)
                .retrieve()
                .body(Map.class);

        String rawAiText = parseGeminiResponse(response);
        return parseSemanticMatchJson(rawAiText, algoResult, resumeTitle, companyName, jobRole);
    }

    public ResumeMatchResponse parseSemanticMatchJson(
            String rawJson,
            SkillMatchingService.SkillMatchResult algoResult,
            String resumeTitle,
            String companyName,
            String jobRole
    ) {
        // Strip markdown code fences if present (```json ... ```)
        String cleaned = rawJson.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        cleaned = cleaned.trim();

        int algorithmicScore = algoResult.getMatchPercentage();
        Set<String> matchedSkills = new TreeSet<>(algoResult.getMatchedSkills());
        Set<String> missingSkills = new TreeSet<>(algoResult.getMissingSkills());

        try {
            JsonNode root = objectMapper.readTree(cleaned);

            int semanticScore = root.has("semanticScore") ? root.get("semanticScore").asInt() : algorithmicScore;
            semanticScore = Math.max(0, Math.min(100, semanticScore));

            // Composite score: 40% algorithmic keywords + 60% semantic depth
            int compositeScore = (int) Math.round((0.40 * algorithmicScore) + (0.60 * semanticScore));
            compositeScore = Math.max(0, Math.min(100, compositeScore));

            if (root.has("additionalMatchedSkills") && root.get("additionalMatchedSkills").isArray()) {
                for (JsonNode node : root.get("additionalMatchedSkills")) {
                    String skill = node.asText().trim();
                    if (!skill.isBlank()) {
                        matchedSkills.add(skill);
                        missingSkills.remove(skill);
                    }
                }
            }

            if (root.has("criticalMissingSkills") && root.get("criticalMissingSkills").isArray()) {
                for (JsonNode node : root.get("criticalMissingSkills")) {
                    String skill = node.asText().trim();
                    if (!skill.isBlank() && !matchedSkills.contains(skill)) {
                        missingSkills.add(skill);
                    }
                }
            }

            String relevantExp = root.has("relevantExperience")
                    ? root.get("relevantExperience").asText()
                    : "Candidate profile evaluated against position expectations.";

            List<String> suggestions = new ArrayList<>();
            if (root.has("improvementSuggestions") && root.get("improvementSuggestions").isArray()) {
                for (JsonNode node : root.get("improvementSuggestions")) {
                    String s = node.asText().trim();
                    if (!s.isBlank()) {
                        suggestions.add(s);
                    }
                }
            }

            if (suggestions.isEmpty()) {
                suggestions = generateDefaultSuggestions(missingSkills);
            }

            return ResumeMatchResponse.builder()
                    .matchPercentage(compositeScore)
                    .algorithmicScore(algorithmicScore)
                    .semanticScore(semanticScore)
                    .matchedSkills(new ArrayList<>(matchedSkills))
                    .missingSkills(new ArrayList<>(missingSkills))
                    .relevantExperience(relevantExp)
                    .improvementSuggestions(suggestions)
                    .resumeTitle(resumeTitle)
                    .companyName(companyName)
                    .jobRole(jobRole)
                    .aiAssisted(true)
                    .build();

        } catch (Exception e) {
            log.warn("Failed to parse Gemini JSON output: {}. Falling back to algorithmic result.", e.getMessage());
            return buildAlgorithmicFallbackResponse(
                    algorithmicScore, matchedSkills, missingSkills, resumeTitle, companyName, jobRole,
                    "Deterministic keyword score calculated via Java engine."
            );
        }
    }

    private ResumeMatchResponse buildAlgorithmicFallbackResponse(
            int score,
            Set<String> matchedSkills,
            Set<String> missingSkills,
            String resumeTitle,
            String companyName,
            String jobRole,
            String expSummary
    ) {
        List<String> suggestions = generateDefaultSuggestions(missingSkills);

        return ResumeMatchResponse.builder()
                .matchPercentage(score)
                .algorithmicScore(score)
                .semanticScore(score)
                .matchedSkills(new ArrayList<>(matchedSkills))
                .missingSkills(new ArrayList<>(missingSkills))
                .relevantExperience(expSummary)
                .improvementSuggestions(suggestions)
                .resumeTitle(resumeTitle)
                .companyName(companyName)
                .jobRole(jobRole)
                .aiAssisted(false)
                .build();
    }

    private List<String> generateDefaultSuggestions(Set<String> missingSkills) {
        List<String> list = new ArrayList<>();
        if (!missingSkills.isEmpty()) {
            list.add("Highlight any existing project or academic exposure to missing skills: " + String.join(", ", missingSkills) + ".");
        }
        list.add("Tailor your summary section to directly mirror the technical terminology in this job posting.");
        list.add("Quantify your project outcomes with metrics (e.g. latency reduced by 30%, throughput increased by 2x).");
        return list;
    }

    private String buildMatchingPrompt(
            String resumeText,
            String jobDescription,
            SkillMatchingService.SkillMatchResult algoResult,
            String companyName,
            String jobRole
    ) {
        return String.format("""
                You are an expert ATS (Applicant Tracking System) and Senior Technical Hiring Manager for %s (%s).
                Objectively evaluate the match between the candidate's resume and the job description.

                CANDIDATE RESUME:
                \"\"\"
                %s
                \"\"\"

                JOB DESCRIPTION:
                \"\"\"
                %s
                \"\"\"

                ALGORITHMIC KEYWORD BASELINE:
                - Matched Skills: %s
                - Missing Skills: %s

                CRITICAL INSTRUCTIONS:
                1. Do NOT invent qualifications or assume skills not clearly demonstrated in the candidate resume.
                2. Evaluate semantic depth, practical project context, and architectural maturity.
                3. Return your response STRICTLY as a single JSON object with NO surrounding markdown or extra text:
                {
                  "semanticScore": <integer between 0 and 100 representing semantic depth and relevance>,
                  "relevantExperience": "<2-3 concise sentences evaluating candidate experience relevance>",
                  "additionalMatchedSkills": ["<skill1>", "<skill2>"],
                  "criticalMissingSkills": ["<high-priority missing skill1>", "<high-priority missing skill2>"],
                  "improvementSuggestions": [
                    "<specific actionable bullet 1>",
                    "<specific actionable bullet 2>",
                    "<specific actionable bullet 3>"
                  ]
                }
                """,
                companyName,
                jobRole,
                resumeText.trim(),
                jobDescription.trim(),
                algoResult.getMatchedSkills(),
                algoResult.getMissingSkills()
        );
    }

    public String parseGeminiResponse(Map<?, ?> response) {
        if (response == null) {
            throw new BadRequestException("AI provider returned an empty response");
        }

        List<?> candidates = (List<?>) response.get("candidates");
        if (candidates == null || candidates.isEmpty()) {
            Map<?, ?> promptFeedback = (Map<?, ?>) response.get("promptFeedback");
            if (promptFeedback != null && promptFeedback.containsKey("blockReason")) {
                throw new BadRequestException("The prompt was blocked by safety filters: " + promptFeedback.get("blockReason"));
            }
            throw new BadRequestException("No recommendations could be generated for this input");
        }

        Map<?, ?> first = (Map<?, ?>) candidates.get(0);
        String finishReason = (String) first.get("finishReason");
        if ("SAFETY".equalsIgnoreCase(finishReason)) {
            throw new BadRequestException("The generated content was blocked by AI safety policies.");
        }

        Map<?, ?> content = (Map<?, ?>) first.get("content");
        if (content == null) {
            throw new BadRequestException("AI response contains no content");
        }

        List<?> parts = (List<?>) content.get("parts");
        if (parts == null || parts.isEmpty()) {
            throw new BadRequestException("AI response contains no text parts");
        }

        Map<?, ?> part = (Map<?, ?>) parts.get(0);
        Object textObj = part.get("text");
        if (textObj == null || textObj.toString().trim().isEmpty()) {
            throw new BadRequestException("AI response contained empty text");
        }

        return textObj.toString().trim();
    }
}
