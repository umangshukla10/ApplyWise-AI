package com.jobtracker.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobtracker.backend.dto.*;
import com.jobtracker.backend.exception.BadRequestException;
import com.jobtracker.backend.exception.ResourceNotFoundException;
import com.jobtracker.backend.exception.UnauthorizedException;
import com.jobtracker.backend.model.*;
import com.jobtracker.backend.repository.JobApplicationRepository;
import com.jobtracker.backend.repository.SavedQuestionRepository;
import com.jobtracker.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Service managing AI Interview Preparation: dynamic question generation via Gemini AI,
 * offline curated question bank fallback, bookmarking, and candidate mastery tracking.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class InterviewPrepService {

    private final SavedQuestionRepository savedQuestionRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api.key:}")
    private String apiKey;

    @Value("${gemini.api.url:https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent}")
    private String apiUrl;

    @Value("${gemini.api.timeout:12000}")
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
     * Generate customized interview questions and structured answers using Gemini AI or curated fallback bank.
     */
    @Transactional(readOnly = true)
    public List<QuestionDto> generateQuestions(QuestionGenerateRequest request) {
        User user = getCurrentUser();

        String companyName = "Target Company";
        String jobRole = "Software Engineer";
        String jobDescription = "";
        Long applicationId = null;

        // 1. Resolve Job Application Context if provided
        if (request.getApplicationId() != null) {
            JobApplication app = jobApplicationRepository.findById(request.getApplicationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job application not found with id: " + request.getApplicationId()));
            if (!app.getUser().getId().equals(user.getId())) {
                throw new UnauthorizedException("You are not authorized to access this job application");
            }
            applicationId = app.getId();
            companyName = Objects.requireNonNullElse(app.getCompanyName(), companyName);
            jobRole = Objects.requireNonNullElse(app.getJobRole(), jobRole);
            jobDescription = Objects.requireNonNullElse(app.getJobDescription(), "");
        } else if (request.getJobDescription() != null && !request.getJobDescription().isBlank()) {
            jobDescription = request.getJobDescription().trim();
        }

        QuestionCategory category = request.getCategory() != null ? request.getCategory() : QuestionCategory.JOB_SPECIFIC;
        QuestionDifficulty difficulty = request.getDifficulty() != null ? request.getDifficulty() : QuestionDifficulty.MID;
        int count = Math.max(1, Math.min(10, request.getCount() > 0 ? request.getCount() : 5));

        // 2. Query Gemini if configured
        if (apiKey != null && !apiKey.trim().isEmpty() && !"your-gemini-api-key-here".equalsIgnoreCase(apiKey.trim())) {
            try {
                List<QuestionDto> generated = callGeminiForQuestions(
                        companyName, jobRole, jobDescription, category, difficulty, count, applicationId
                );
                if (!generated.isEmpty()) {
                    return markSavedQuestions(user.getId(), generated);
                }
            } catch (Exception ex) {
                log.warn("Gemini question generation failed ({}). Gracefully falling back to curated question bank.", ex.getMessage());
            }
        } else {
            log.info("Gemini API key is unconfigured. Delivering questions from curated question bank.");
        }

        // 3. Fallback: Curated Offline Question Bank
        List<QuestionDto> fallbackQuestions = getCuratedFallbackQuestions(category, difficulty, count, applicationId, companyName, jobRole);
        return markSavedQuestions(user.getId(), fallbackQuestions);
    }

    /**
     * Bookmark / save an interview question for candidate practice.
     */
    @Transactional
    public QuestionDto saveQuestion(QuestionSaveRequest request) {
        User user = getCurrentUser();

        JobApplication app = null;
        if (request.getApplicationId() != null) {
            app = jobApplicationRepository.findById(request.getApplicationId())
                    .orElseThrow(() -> new ResourceNotFoundException("Job application not found with id: " + request.getApplicationId()));
            if (!app.getUser().getId().equals(user.getId())) {
                throw new UnauthorizedException("You are not authorized to link this job application");
            }
        }

        String keyPointsString = null;
        if (request.getExpectedKeyPoints() != null && !request.getExpectedKeyPoints().isEmpty()) {
            keyPointsString = String.join("\n", request.getExpectedKeyPoints());
        }

        SavedQuestion savedQuestion = SavedQuestion.builder()
                .user(user)
                .jobApplication(app)
                .question(request.getQuestion())
                .category(request.getCategory())
                .difficulty(request.getDifficulty())
                .expectedKeyPoints(keyPointsString)
                .sampleAnswer(request.getSampleAnswer())
                .explanation(request.getExplanation())
                .userNotes(request.getUserNotes())
                .isBookmarked(true)
                .isMastered(false)
                .build();

        SavedQuestion saved = savedQuestionRepository.save(savedQuestion);
        log.info("User {} saved interview question id {} ({})", user.getEmail(), saved.getId(), saved.getCategory());
        return QuestionDto.fromEntity(saved);
    }

    /**
     * Retrieve saved / bookmarked questions for the current authenticated user with optional filters.
     */
    @Transactional(readOnly = true)
    public List<QuestionDto> getSavedQuestions(QuestionCategory category, Boolean bookmarked, Boolean mastered) {
        User user = getCurrentUser();

        List<SavedQuestion> questions;
        if (category != null) {
            questions = savedQuestionRepository.findByUserIdAndCategoryOrderByCreatedAtDesc(user.getId(), category);
        } else if (Boolean.TRUE.equals(bookmarked)) {
            questions = savedQuestionRepository.findByUserIdAndIsBookmarkedTrueOrderByCreatedAtDesc(user.getId());
        } else if (mastered != null) {
            questions = savedQuestionRepository.findByUserIdAndIsMasteredOrderByCreatedAtDesc(user.getId(), mastered);
        } else {
            questions = savedQuestionRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        }

        return questions.stream()
                .map(QuestionDto::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Update mastery status, bookmark flag, or personal study notes on a saved question.
     */
    @Transactional
    public QuestionDto updateSavedQuestion(Long id, QuestionUpdateRequest request) {
        User user = getCurrentUser();
        SavedQuestion question = savedQuestionRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Saved question not found with id: " + id));

        if (request.getUserNotes() != null) {
            question.setUserNotes(request.getUserNotes());
        }
        if (request.getIsBookmarked() != null) {
            question.setBookmarked(request.getIsBookmarked());
        }
        if (request.getIsMastered() != null) {
            question.setMastered(request.getIsMastered());
        }

        SavedQuestion updated = savedQuestionRepository.save(question);
        log.info("User {} updated question id {} (mastered={})", user.getEmail(), updated.getId(), updated.isMastered());
        return QuestionDto.fromEntity(updated);
    }

    /**
     * Delete a saved question.
     */
    @Transactional
    public void deleteSavedQuestion(Long id) {
        User user = getCurrentUser();
        SavedQuestion question = savedQuestionRepository.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Saved question not found with id: " + id));

        savedQuestionRepository.delete(question);
        log.info("User {} deleted saved question id {}", user.getEmail(), id);
    }

    /**
     * Get candidate study statistics (total saved, mastered count, practice percentage).
     */
    @Transactional(readOnly = true)
    public StudyStatsDto getStudyStats() {
        User user = getCurrentUser();
        long total = savedQuestionRepository.countByUserId(user.getId());
        long mastered = savedQuestionRepository.countByUserIdAndIsMasteredTrue(user.getId());
        long needsPractice = Math.max(0, total - mastered);

        int percentage = total > 0 ? (int) Math.round(((double) mastered / total) * 100.0) : 0;

        return StudyStatsDto.builder()
                .totalSaved(total)
                .masteredCount(mastered)
                .needsPracticeCount(needsPractice)
                .masteryPercentage(percentage)
                .build();
    }

    // ==========================================
    // Internal AI Communication & Parsing
    // ==========================================

    private List<QuestionDto> callGeminiForQuestions(
            String companyName,
            String jobRole,
            String jobDescription,
            QuestionCategory category,
            QuestionDifficulty difficulty,
            int count,
            Long applicationId
    ) {
        String prompt = buildPrompt(companyName, jobRole, jobDescription, category, difficulty, count);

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

        return parseGeminiResponse(response, category, difficulty, applicationId, companyName, jobRole);
    }

    private List<QuestionDto> parseGeminiResponse(
            Map<?, ?> response,
            QuestionCategory fallbackCat,
            QuestionDifficulty fallbackDiff,
            Long applicationId,
            String companyName,
            String jobRole
    ) {
        if (response == null || !response.containsKey("candidates")) {
            return Collections.emptyList();
        }

        List<?> candidates = (List<?>) response.get("candidates");
        if (candidates == null || candidates.isEmpty()) {
            return Collections.emptyList();
        }

        Map<?, ?> first = (Map<?, ?>) candidates.get(0);
        Map<?, ?> content = (Map<?, ?>) first.get("content");
        if (content == null || !content.containsKey("parts")) {
            return Collections.emptyList();
        }

        List<?> parts = (List<?>) content.get("parts");
        if (parts == null || parts.isEmpty()) {
            return Collections.emptyList();
        }

        Map<?, ?> part = (Map<?, ?>) parts.get(0);
        String rawText = Objects.toString(part.get("text"), "").trim();

        // Strip markdown code fences if wrapped
        if (rawText.startsWith("```json")) {
            rawText = rawText.substring(7);
        } else if (rawText.startsWith("```")) {
            rawText = rawText.substring(3);
        }
        if (rawText.endsWith("```")) {
            rawText = rawText.substring(0, rawText.length() - 3);
        }
        rawText = rawText.trim();

        try {
            JsonNode root = objectMapper.readTree(rawText);
            JsonNode questionsArray = root.isArray() ? root : root.get("questions");
            if (questionsArray == null || !questionsArray.isArray()) {
                return Collections.emptyList();
            }

            List<QuestionDto> result = new ArrayList<>();
            for (JsonNode qNode : questionsArray) {
                String qText = qNode.path("question").asText("");
                if (qText.isBlank()) continue;

                QuestionCategory cat = QuestionCategory.fromString(qNode.path("category").asText(fallbackCat.name()));
                QuestionDifficulty diff = QuestionDifficulty.fromString(qNode.path("difficulty").asText(fallbackDiff.name()));

                List<String> keyPoints = new ArrayList<>();
                JsonNode kpNode = qNode.path("expectedKeyPoints");
                if (kpNode.isArray()) {
                    for (JsonNode kp : kpNode) {
                        keyPoints.add(kp.asText());
                    }
                }

                String sampleAnswer = qNode.path("sampleAnswer").asText("");
                String explanation = qNode.path("explanation").asText("");

                result.add(QuestionDto.builder()
                        .question(qText)
                        .category(cat)
                        .difficulty(diff)
                        .expectedKeyPoints(keyPoints)
                        .sampleAnswer(sampleAnswer)
                        .explanation(explanation)
                        .applicationId(applicationId)
                        .companyName(companyName)
                        .jobRole(jobRole)
                        .isBookmarked(false)
                        .isMastered(false)
                        .build());
            }
            return result;
        } catch (Exception e) {
            log.warn("Failed to parse Gemini generated questions JSON: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    private String buildPrompt(
            String companyName,
            String jobRole,
            String jobDescription,
            QuestionCategory category,
            QuestionDifficulty difficulty,
            int count
    ) {
        return String.format("""
                You are a Principal Engineering Lead and Technical Interviewer at %s hiring for a %s role.
                Generate exactly %d targeted, high-yield interview questions focusing on category: %s at difficulty level: %s.

                TARGET JOB CONTEXT:
                \"\"\"
                %s
                \"\"\"

                INSTRUCTIONS:
                1. For technical questions (JAVA, SPRING_BOOT, SQL, SYSTEM_DESIGN), focus on real-world engineering trade-offs, architecture, and edge cases.
                2. For BEHAVIORAL questions, craft questions that evaluate ownership, collaboration, and incident handling using the STAR framework.
                3. Provide thorough, comprehensive sample answers that demonstrate senior-level technical depth.
                4. Output STRICT JSON only. No markdown formatting around the output other than standard JSON:
                {
                  "questions": [
                    {
                      "question": "<concise interview question>",
                      "category": "%s",
                      "difficulty": "%s",
                      "expectedKeyPoints": [
                        "<core concept 1>",
                        "<core concept 2>",
                        "<core concept 3>"
                      ],
                      "sampleAnswer": "<detailed professional sample answer>",
                      "explanation": "<why this question is asked and common mistakes to avoid>"
                    }
                  ]
                }
                """,
                companyName,
                jobRole,
                count,
                category.getDisplayName(),
                difficulty.getDisplayName(),
                jobDescription.isBlank() ? "Standard modern enterprise Java stack (Java 21, Spring Boot, Microservices, PostgreSQL, Cloud)." : jobDescription,
                category.name(),
                difficulty.name()
        );
    }

    private List<QuestionDto> markSavedQuestions(Long userId, List<QuestionDto> questions) {
        List<SavedQuestion> saved = savedQuestionRepository.findByUserIdOrderByCreatedAtDesc(userId);
        Set<String> savedTexts = saved.stream()
                .map(s -> s.getQuestion().trim().toLowerCase())
                .collect(Collectors.toSet());

        for (QuestionDto q : questions) {
            if (savedTexts.contains(q.getQuestion().trim().toLowerCase())) {
                q.setBookmarked(true);
            }
        }
        return questions;
    }

    // ==========================================
    // Curated High-Yield Offline Question Bank
    // ==========================================

    private List<QuestionDto> getCuratedFallbackQuestions(
            QuestionCategory category,
            QuestionDifficulty difficulty,
            int count,
            Long applicationId,
            String companyName,
            String jobRole
    ) {
        List<QuestionDto> pool = new ArrayList<>();

        // Java Questions
        pool.add(QuestionDto.builder()
                .question("How does the JVM Garbage Collector manage memory across Eden, Survivor, and Tenured spaces, and how do Virtual Threads in Java 21 change concurrency?")
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.SENIOR)
                .expectedKeyPoints(List.of("Generational GC hypothesis", "Eden allocation & minor GC copy to Survivor", "Promotion to Tenured/Old generation", "Virtual threads lightweight 1:N mapping over carrier OS threads"))
                .sampleAnswer("The HotSpot JVM organizes heap memory into the Young Generation (Eden and two Survivor spaces S0/S1) and Old (Tenured) Generation based on the weak generational hypothesis that most objects die young. In Java 21, Project Loom introduced Virtual Threads which are lightweight threads managed by the JVM runtime rather than 1:1 OS kernel threads. While platform threads cost ~1MB stack memory and context switching overhead, virtual threads occupy shallow heap memory and yield carrier threads during non-blocking I/O, allowing applications to scale to millions of concurrent tasks.")
                .explanation("Evaluates internal JVM architecture understanding and modern Java 21 concurrency knowledge.")
                .build());

        pool.add(QuestionDto.builder()
                .question("Explain the internal working of ConcurrentHashMap in Java and why it is superior to Collections.synchronizedMap.")
                .category(QuestionCategory.JAVA)
                .difficulty(QuestionDifficulty.MID)
                .expectedKeyPoints(List.of("Lock striping / CAS operations", "Node array with synchronized bucket head", "Non-blocking reads via volatile values", "SynchronizedMap locks the entire collection on every operation"))
                .sampleAnswer("In Java 8+, ConcurrentHashMap eliminates coarse segment locking and uses an array of Node buckets with Compare-And-Swap (CAS) for empty bucket insertions and synchronized locks on individual bucket head nodes for hash collisions. Read operations are entirely non-blocking because table references and value fields are marked volatile. In contrast, Collections.synchronizedMap wraps every call in a mutex that blocks all concurrent readers and writers, severely bottlenecking multi-threaded applications.")
                .explanation("Tests data structure internals, thread safety mechanics, and lock contention trade-offs.")
                .build());

        // Spring Boot Questions
        pool.add(QuestionDto.builder()
                .question("How does Spring manage transaction rollbacks with @Transactional, and under what conditions might a rollback fail to execute?")
                .category(QuestionCategory.SPRING_BOOT)
                .difficulty(QuestionDifficulty.SENIOR)
                .expectedKeyPoints(List.of("AOP proxy interception", "Default rollback only on RuntimeException and Error", "Checked exceptions require rollbackFor = Exception.class", "Self-invocation bypasses Spring proxy"))
                .sampleAnswer("Spring's @Transactional relies on dynamic proxies (CGLIB or JDK dynamic proxies) to intercept method calls. By default, Spring only rolls back transactions on unchecked exceptions (RuntimeException and Error), not checked exceptions. Common failure scenarios include: 1) Self-invocation (calling an annotated method from within the same class, bypassing the proxy); 2) Swallowing exceptions in a try-catch block without rethrowing; 3) Catching a checked exception without specifying @Transactional(rollbackFor = Exception.class); and 4) Applying @Transactional to non-public methods.")
                .explanation("One of the most frequent enterprise production bugs; interviewers check if you know proxy limitations.")
                .build());

        pool.add(QuestionDto.builder()
                .question("Explain the Spring Bean Lifecycle from bean definition to destruction.")
                .category(QuestionCategory.SPRING_BOOT)
                .difficulty(QuestionDifficulty.MID)
                .expectedKeyPoints(List.of("BeanDefinition loading & instantiation", "Dependency Injection (populating properties)", "Aware interfaces (BeanNameAware, ApplicationContextAware)", "BeanPostProcessor (before and after initialization)", "@PostConstruct & InitializingBean", "@PreDestroy & DisposableBean"))
                .sampleAnswer("The lifecycle begins with Spring scanning configurations to create BeanDefinitions. The BeanFactory instantiates the bean via reflection and injects dependencies. Next, Aware interfaces (like BeanNameAware and ApplicationContextAware) are called. Before initialization, custom BeanPostProcessor postProcessBeforeInitialization() hooks run. Then @PostConstruct, InitializingBean.afterPropertiesSet(), and custom init-methods execute. PostProcessAfterInitialization() runs next, where AOP dynamic proxies are typically wrapped. Finally, on shutdown, @PreDestroy and DisposableBean.destroy() execute.")
                .explanation("Essential core Spring concept determining how containers instantiate and manage dependencies.")
                .build());

        // SQL Questions
        pool.add(QuestionDto.builder()
                .question("How do B-Tree indexes work in PostgreSQL, and how would you diagnose and fix a slow query using EXPLAIN ANALYZE?")
                .category(QuestionCategory.SQL)
                .difficulty(QuestionDifficulty.SENIOR)
                .expectedKeyPoints(List.of("B-Tree balanced tree traversal in O(log N)", "Composite index column order (leftmost prefix rule)", "Seq Scan vs Index Scan / Index Only Scan", "EXPLAIN ANALYZE actual vs estimated cost, buffer hit ratio"))
                .sampleAnswer("PostgreSQL B-Tree indexes maintain a balanced multi-level tree structure of root, branch, and leaf pages pointing to heap tuple IDs (TIDs), enabling O(log N) searches for equality and range queries. To diagnose a slow query, we run EXPLAIN (ANALYZE, BUFFERS) to view the execution plan, examining where time is spent. If a 'Seq Scan' is performed on large tables, we check if an index exists or if an index is ignored due to functions on columns (e.g. LOWER(email)). We also look for high disk read buffers versus cache hits, high cost nested loop joins that could benefit from hash joins, and stale table statistics requiring an ANALYZE command.")
                .explanation("Tests database internals, index design efficiency, and production query tuning skills.")
                .build());

        pool.add(QuestionDto.builder()
                .question("What is the N+1 select problem in Spring Data JPA/Hibernate, and what are the best strategies to resolve it?")
                .category(QuestionCategory.SQL)
                .difficulty(QuestionDifficulty.MID)
                .expectedKeyPoints(List.of("Lazy loading triggering individual queries per parent entity", "JOIN FETCH in JPQL", "EntityGraph with attributePaths", "BatchSize annotation for chunked fetching"))
                .sampleAnswer("The N+1 problem occurs when fetching N parent records, and subsequent access to a lazily-loaded @OneToMany or @ManyToOne child relationship triggers N additional independent SQL queries. Solutions include: 1) Using 'JOIN FETCH' in explicit JPQL queries to load parents and children in a single SQL JOIN; 2) Applying @EntityGraph(attributePaths = {\"children\"}) on repository methods; 3) Setting @BatchSize(size = 50) on the entity collection to fetch children in batches via SQL 'IN' clauses; or 4) Using DTO projections to query only the necessary fields.")
                .explanation("Classic JPA performance issue that every Java backend developer must understand how to diagnose and prevent.")
                .build());

        // System Design Questions
        pool.add(QuestionDto.builder()
                .question("Design a distributed, high-throughput Rate Limiter for an API gateway handling 50,000 requests per second.")
                .category(QuestionCategory.SYSTEM_DESIGN)
                .difficulty(QuestionDifficulty.SENIOR)
                .expectedKeyPoints(List.of("Token Bucket or Sliding Window Counter algorithm", "Redis for distributed counter / Lua script for atomic checks", "Graceful 429 response with Retry-After header", "Local in-memory cache layer to reduce Redis network hops"))
                .sampleAnswer("We design the rate limiter using the Token Bucket or Sliding Window Log algorithm implemented with distributed Redis clusters. To ensure atomicity and eliminate race conditions across multiple API gateway nodes, we execute a single Redis Lua script that checks and updates request tokens atomically. To handle 50k RPS without saturating Redis, we implement a two-tier architecture: local in-memory batching (e.g., Caffeine cache) for instant micro-window enforcement, synchronized with Redis asynchronously or partitioned by client IP/API token across Redis cluster shards. When limits are exceeded, return HTTP 429 Too Many Requests with headers 'Retry-After' and 'X-RateLimit-Remaining'.")
                .explanation("Tests distributed systems thinking, caching architectures, and concurrency controls.")
                .build());

        // Behavioral Questions
        pool.add(QuestionDto.builder()
                .question("Tell me about a time you encountered a critical production incident. How did you diagnose, resolve, and prevent it from recurring?")
                .category(QuestionCategory.BEHAVIORAL)
                .difficulty(QuestionDifficulty.SENIOR)
                .expectedKeyPoints(List.of("Situation: Context and business impact", "Task: Immediate responsibility", "Action: Triage, mitigation (rollback/hotfix), blameless post-mortem", "Result: System restored and long-term automated guardrails added"))
                .sampleAnswer("Situation: In my previous project, a deployment caused memory leaks and thread exhaustion under high traffic, elevating error rates to 15%. Task: As backend lead, my responsibility was restoring service immediately while communicating transparently with stakeholders. Action: I immediately triggered an automated rollback to the last stable release, stabilizing customer traffic within 4 minutes. In staging, I analyzed heap dumps using Eclipse Memory Analyzer, identifying an unbounded in-memory cache without TTL. I replaced it with an LRU cache with eviction policies and added circuit breakers. Result: We implemented automated heap threshold alerts in Datadog and held a blameless post-mortem, preventing similar recurrences.")
                .explanation("Evaluates composure under pressure, methodical troubleshooting, and engineering accountability.")
                .build());

        // Filter pool by requested category and difficulty if specified
        List<QuestionDto> filtered = pool.stream()
                .filter(q -> category == QuestionCategory.JOB_SPECIFIC || q.getCategory() == category)
                .filter(q -> difficulty == null || q.getDifficulty() == difficulty)
                .collect(Collectors.toList());

        // If filter is too narrow, fall back to full pool
        List<QuestionDto> resultPool = filtered.isEmpty() ? pool : filtered;
        Collections.shuffle(resultPool);

        return resultPool.stream()
                .limit(count)
                .map(q -> QuestionDto.builder()
                        .question(q.getQuestion())
                        .category(q.getCategory())
                        .difficulty(q.getDifficulty())
                        .expectedKeyPoints(q.getExpectedKeyPoints())
                        .sampleAnswer(q.getSampleAnswer())
                        .explanation(q.getExplanation())
                        .applicationId(applicationId)
                        .companyName(companyName)
                        .jobRole(jobRole)
                        .isBookmarked(false)
                        .isMastered(false)
                        .build())
                .collect(Collectors.toList());
    }
}
