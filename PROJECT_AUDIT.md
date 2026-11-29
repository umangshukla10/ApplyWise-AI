# ApplyWise AI – Comprehensive Codebase Audit & System Readiness Report

**Project Name:** ApplyWise AI – Smart Job Application & Career Assistant
**Original Base:** `job-tracker-dev`
**Audit Date:** November 2026
**Auditor:** Senior Java Backend Architect & Full-Stack AI Integration Specialist
**Status:** Phase 1 Completed – Awaiting Approval for Phase 2

---

## 1. Executive Summary

The existing repository `job-tracker-dev` provides a baseline full-stack template featuring a Spring Boot 3.5.0 backend with JWT authentication and a React 19 frontend. It implements rudimentary CRUD operations for job applications and a simple Gemini AI integration for resume tips.

However, the codebase currently suffers from severe foundational defects:
- Missing runtime and test configuration files causing automated tests to fail immediately.
- Broken Maven wrapper configuration (`.mvn/wrapper` missing).
- Dangerous JWT key derivation logic vulnerable to algorithm key size rejections.
- Inadequate exception handling (all runtime exceptions default to HTTP 400).
- Unvalidated API inputs across all endpoints.
- Misleading hardcoded sample data displayed on the frontend.
- Absence of transaction management, date abstraction (`String` used instead of `LocalDate`/`LocalDateTime`), controlled status enums, pagination, and search capabilities.
- Lack of all major core modules requested for ApplyWise AI: Resume Management (PDF parsing), Algorithmic + AI Resume Matcher, AI Interview Preparation, and Interview Management.

This audit provides a complete blueprint of the current state, identified vulnerabilities, gap analysis against requirements, and an actionable, phased evolution path to turn this project into the production-ready **ApplyWise AI** career assistant.

---

## 2. System & Runtime Environment Audit

| Component | Target Requirement | Detected Local State | Status & Action Needed |
| :--- | :--- | :--- | :--- |
| **Operating System** | macOS (Darwin 12.7.6 x86_64) | macOS 12.7.6 | Supported |
| **Java Runtime** | Java 21 LTS | Oracle JDK 21.0.12.1 at `/Library/Java/JavaVirtualMachines/jdk-21.jdk/Contents/Home` | Installed & verified. Requires `JAVA_HOME` configuration in build tasks. |
| **Maven Build Tool** | Maven 3.8+ | Apache Maven 3.9.16 cached at `~/.m2/wrapper/dists/apache-maven-3.9.16-bin/.../bin/mvn` | Installed. `backend/mvnw` lacks executable permissions and `.mvn/wrapper/maven-wrapper.properties` is missing from git. Must be restored in Phase 2. |
| **Database** | PostgreSQL | Port 5432 not currently running locally; `psql` not installed in PATH. | Production uses PostgreSQL (or Neon/Docker). Automated testing requires H2 in-memory profile (`application-test.yml`) so tests pass hermetically without external database dependencies. |
| **Node.js & npm** | Node.js 18+ / npm | Node/npm not detected in standard system PATH. | Documented for local environment execution. Vite React code verified via static source audit. |
| **Containerization** | Docker & Docker Compose | `docker-compose.yml` present; Docker CLI not in default PATH. | Multi-container setup provided for Postgres + Spring Boot + React. |

---

## 3. Existing Architecture

### 3.1 Backend Architecture (`com.jobtracker.backend`)
```
backend/
├── pom.xml                                   # Spring Boot 3.5.0, Java 21, JJWT 0.11.5, Lombok, PostgreSQL
└── src/
    ├── main/
    │   ├── java/com/jobtracker/backend/
    │   │   ├── BackendApplication.java       # Spring Boot main entrypoint
    │   │   ├── config/
    │   │   │   └── SecurityConfig.java       # Web security, CORS, DaoAuthenticationProvider, stateless session
    │   │   ├── controller/
    │   │   │   ├── AuthController.java       # /api/auth/register, /api/auth/login
    │   │   │   ├── ApplicationController.java# /api/applications (GET, POST, PUT, DELETE)
    │   │   │   └── AiController.java         # /api/ai/resume-tips
    │   │   ├── dto/
    │   │   │   ├── ApplicationRequest.java   # DTO without Bean Validation
    │   │   │   ├── ApplicationResponse.java  # Basic application response DTO
    │   │   │   ├── AuthResponse.java         # Token, name, email response
    │   │   │   ├── LoginRequest.java         # Unvalidated login DTO
    │   │   │   └── RegisterRequest.java      # Unvalidated registration DTO
    │   │   ├── exception/
    │   │   │   └── GlobalExceptionHandler.java # Catch-all handlers returning map structures
    │   │   ├── model/
    │   │   │   ├── User.java                 # Entity: id, name, email, password
    │   │   │   └── JobApplication.java       # Entity: id, company, role, status, date (String), notes, user
    │   │   ├── repository/
    │   │   │   ├── UserRepository.java       # findByEmail, existsByEmail
    │   │   │   └── JobApplicationRepository.java # findByUserId
    │   │   ├── security/
    │   │   │   ├── JwtAuthFilter.java        # OncePerRequestFilter extracting Bearer token
    │   │   │   └── JwtService.java           # JJWT token generation, claim extraction, signing key
    │   │   └── service/
    │   │       ├── AuthService.java          # User registration and authentication logic
    │   │       ├── ApplicationService.java   # CRUD operations for applications
    │   │       └── AiService.java            # RestClient calling Gemini API
    │   └── resources/
    │       └── application.yml.example       # Example config; NO active application.yml exists
    └── test/
        └── java/com/jobtracker/backend/
            └── BackendApplicationTests.java  # Solitary contextLoads() test (currently fails)
```

### 3.2 Frontend Architecture (`frontend`)
```
frontend/
├── package.json                              # React 19.2.4, Vite 8.0.1, React Router 7.13.2, Axios 1.14.0, TailwindCSS 3.4.19
├── vite.config.js                            # Vite config with React plugin and Babel React Compiler
├── src/
│   ├── main.jsx                              # React root mounting
│   ├── App.jsx                               # Router setup with AuthProvider and ProtectedRoute
│   ├── api/
│   │   ├── axios.js                          # Axios instance with request interceptor (Bearer token) and 401 redirect
│   │   ├── auth.js                           # registerUser, loginUser
│   │   ├── applications.js                   # getApplications, createApplications, updateApplications, deleteApplications
│   │   └── ai.js                             # getResumeTips
│   ├── context/
│   │   └── AuthContext.jsx                   # Token state in localStorage
│   ├── components/
│   │   ├── Navbar.jsx                        # Top navigation bar
│   │   ├── ProtectedRoute.jsx                # Route guard checking token existence
│   │   ├── AddApplicationModal.jsx           # Form modal for creating applications
│   │   └── EditApplicationModal.jsx          # Form modal for editing applications
│   └── pages/
│       ├── LoginPage.jsx                     # Email/password login form
│       ├── RegisterPage.jsx                  # Name/email/password registration form
│       ├── DashboardPage.jsx                 # Client-filtered summary metrics and Kanban board
│       ├── ApplicationsPage.jsx              # Tabular view of applications with mock data fallback
│       └── AiAdvisorPage.jsx                 # Textarea for job description + Gemini advice display
```

---

## 4. Existing Functionality Audit

| Feature Area | Current Implementation Details | Operational Assessment |
| :--- | :--- | :--- |
| **Authentication & Authorization** | Email + BCrypt password hashing. Generates HS256 JWT tokens with 24h expiration. `JwtAuthFilter` validates incoming requests. | **Working with security flaws.** Missing token exception handling; weak key derivation logic; no user profile retrieval endpoint. |
| **Job Application CRUD** | Users can create, read, update, and delete applications. Applications are mapped to the authenticated user ID. | **Partial / Fragile.** Dates are stored as unformatted strings. Status is an unconstrained string. No pagination, sorting, or filtering. Ownership check performs eager/lazy user object traversing outside of transactional context. |
| **Kanban Board** | Hardcoded status columns (`Applied`, `Interview`, `Offer`, `Rejected`) rendered on the Dashboard page. | **UI Only.** Does not support HTML5 / interactive drag-and-drop state persistence. Statuses are filtered in-memory from a single unpaginated list. |
| **Application Statistics** | Dashboard counts applications by status. | **Client-side only.** Frontend iterates through applications array using `.filter()`. Violates requirement for backend-calculated statistics. Missing conversion rate and monthly trends. |
| **AI Resume Advisor** | Form submits `jobDescription` string to `/api/ai/resume-tips`. Calls Gemini API (`gemini-2.5-flash`) via `RestClient`. | **Primitive & Unstable.** Parses untyped response without null-safety; lacks timeout and error handling. Does not accept resume text or calculate match percentages. |

---

## 5. Identified Bugs, Security Concerns & Code Flaws

### 🚨 Critical Severity

#### 1. Missing `application.yml` and Broken Automated Tests
- **Location:** `backend/src/main/resources/application.yml`
- **Issue:** Only `application.yml.example` is present. When `mvn test` runs, Spring Boot cannot find a configured datasource and throws:
  `BeanCreationException: Error creating bean with name 'dataSource': Failed to determine a suitable driver class`
- **Impact:** Continuous integration and local tests fail immediately out of the box.
- **Fix:** Provide a default `application.yml` with sensible environment variable fallbacks, and an isolated `application-test.yml` using H2 in-memory DB for unit/integration testing.

#### 2. Insecure & Broken HMAC-SHA Key Derivation in `JwtService`
- **Location:** [JwtService.java](backend/src/main/java/com/jobtracker/backend/security/JwtService.java#L22-L25)
- **Code:**
  ```java
  private Key getSigningKey() {
      byte[] KeyBytes = Base64.getEncoder().encode(secret.getBytes());
      return Keys.hmacShaKeyFor(KeyBytes);
  }
  ```
- **Issue:** Base64 *encoding* is applied to raw secret bytes instead of base64 *decoding* or using standard raw bytes. If `jwt.secret` is shorter than 24 ASCII characters (e.g., `your-secret-key-here` = 20 bytes -> 28 base64 bytes = 224 bits), JJWT throws `WeakKeyException` because HS256 strictly mandates at least 256 bits (32 bytes).
- **Fix:** Enforce minimum 256-bit secure secret key, decode Base64 properly with `Decoders.BASE64.decode()`, or generate a robust cryptographic signing key.

#### 3. Uncaught JWT Exceptions in `JwtAuthFilter`
- **Location:** [JwtAuthFilter.java](backend/src/main/java/com/jobtracker/backend/security/JwtAuthFilter.java#L34-L46)
- **Issue:** When an expired, malformed, or tampered JWT is sent, `jwtService.extractEmail(token)` immediately throws `ExpiredJwtException` or `MalformedJwtException`. Because there is no `try-catch` block around token parsing in `doFilterInternal`, the exception bubbles up unhandled, returning HTTP 500 Internal Server Error instead of HTTP 401 Unauthorized.
- **Fix:** Wrap token validation in a try-catch block and let the security filter chain proceed or write a clean 401 response.

#### 4. Fragile Untyped Response Extraction in `AiService`
- **Location:** [AiService.java](backend/src/main/java/com/jobtracker/backend/service/AiService.java#L42-L48)
- **Code:**
  ```java
  var candidates = (List<?>) response.get("candidates");
  var first = (Map<?, ?>) candidates.get(0);
  var content = (Map<?,?>) first.get("content");
  var parts = (List<?>) content.get("parts");
  var part = (Map<?, ?>) parts.get(0);
  return part.get("text").toString();
  ```
- **Issue:** If Gemini returns a rate-limit error (HTTP 429), API quota exceeded, prompt safety block, or unexpected JSON schema, this sequence causes immediate `NullPointerException` or `IndexOutOfBoundsException`.
- **Fix:** Model Gemini requests/responses with typed DTOs, implement null-safety checks, connection/read timeouts, and meaningful error messages.

### ⚠️ High Severity

#### 5. Broken JavaScript Method in `DashboardPage.jsx`
- **Location:** [DashboardPage.jsx](frontend/src/pages/DashboardPage.jsx#L45)
- **Code:** `console.err("Failed to load applications");`
- **Issue:** `console.err` does not exist in standard JavaScript. Invoking it causes a runtime TypeError in browsers when an API error occurs, crashing error handling. Must be `console.error`.

#### 6. Misleading Hardcoded Sample Data in `ApplicationsPage.jsx`
- **Location:** [ApplicationsPage.jsx](frontend/src/pages/ApplicationsPage.jsx#L11-L43)
- **Code:**
  ```javascript
  const [applications, setApplications] = useState(SAMPLE_DATA);
  ```
- **Issue:** Initial state contains hardcoded mock entries (Google, Netflix, Amazon). If the backend is down or returns an error, the user still sees fake applications. The master prompt explicitly forbids misleading sample data in production views.
- **Fix:** Initialize `applications` with `[]` and show a distinct loading skeleton or error state if API fails.

#### 7. Indiscriminate HTTP 400 for All Exceptions in `GlobalExceptionHandler`
- **Location:** [GlobalExceptionHandler.java](backend/src/main/java/com/jobtracker/backend/exception/GlobalExceptionHandler.java#L14-L21)
- **Issue:** Any `RuntimeException` (including "User not found", "Application not found", "Unauthorized") returns HTTP 400 Bad Request.
- **Fix:** Create custom domain exceptions (`ResourceNotFoundException`, `UnauthorizedException`, `DuplicateResourceException`) and map them to standard HTTP status codes (404, 403, 409).

#### 8. Total Absence of Bean Validation on DTOs and Controllers
- **Location:** DTOs in `com.jobtracker.backend.dto.*` and all controllers.
- **Issue:** Fields lack `@NotBlank`, `@Email`, `@Size`, `@NotNull`. Controllers do not use `@Valid`. Users can submit blank names, invalid emails, empty passwords, and empty job applications.
- **Fix:** Add standard Jakarta validation constraints to all DTOs and `@Valid` to controller endpoints, with a `MethodArgumentNotValidException` handler in `GlobalExceptionHandler`.

#### 9. Malformed CORS Configuration with Trailing Slash
- **Location:** [SecurityConfig.java](backend/src/main/java/com/jobtracker/backend/config/SecurityConfig.java#L61)
- **Code:** `config.setAllowedOrigins(List.of("https://job-tracker-hazel.vercel.app/","http://localhost:5173"));`
- **Issue:** The browser `Origin` header never includes a trailing slash (e.g., `https://job-tracker-hazel.vercel.app`). The trailing slash in the configuration will cause CORS preflight failures on production Vercel deployments.

### 🟡 Medium Severity

#### 10. Inefficient & Unsafe Ownership Verification in `ApplicationService`
- **Location:** [ApplicationService.java](backend/src/main/java/com/jobtracker/backend/service/ApplicationService.java#L65-L70)
- **Issue:** `jobApplicationRepository.findById(id)` fetches the entity without filtering by `user_id`. Then `app.getUser().getId().equals(user.getId())` is called. Because `user` is `FetchType.LAZY` and `open-in-view` is disabled, this can trigger lazy-loading issues outside a transaction.
- **Fix:** Add `findByIdAndUserId(Long id, Long userId)` to `JobApplicationRepository` to enforce database-level tenant isolation.

#### 11. Lack of Transaction Management (`@Transactional`)
- **Location:** `AuthService.java`, `ApplicationService.java`
- **Issue:** Neither service uses Spring's `@Transactional`. Database writes and multi-step queries lack transaction boundaries.
- **Fix:** Annotate service methods with `@Transactional` or `@Transactional(readOnly = true)`.

#### 12. Storage of Dates as Freeform Strings
- **Location:** [JobApplication.java](backend/src/main/java/com/jobtracker/backend/model/JobApplication.java#L31)
- **Issue:** `private String date;` prevents proper database indexing, date sorting, deadline alerting, and calendar queries.
- **Fix:** Migrate to `LocalDate` for dates and `LocalDateTime` for timestamps.

#### 13. Broken Maven Wrapper Configuration
- **Location:** `backend/.mvn/`
- **Issue:** `mvnw` shell script exists, but `.mvn/wrapper/maven-wrapper.properties` is missing, causing `./mvnw` to abort with `No such file or directory`. File permissions on `mvnw` are also non-executable (`644`).

---

## 6. Gap Analysis: Master Requirements vs. Existing Codebase

| Feature / Requirement | In Current Codebase? | Implementation Required for ApplyWise AI |
| :--- | :---: | :--- |
| **Brand Identity: ApplyWise AI** | ❌ No ("JobTracker") | Rebrand header, page titles, navigation, metadata, and logos across all frontend pages and backend docs. |
| **FEATURE A: Advanced Job Application Management** | ⚠️ Partial (minimal) | Extend schema: `companyName`, `jobTitle`, `jobDescription`, `jobLocation`, `jobType`, `salaryRange`, `applicationDate` (`LocalDate`), `applicationDeadline` (`LocalDate`), `status` (Enum: `Applied`, `Shortlisted`, `Interview`, `Offered`, `Rejected`, `Withdrawn`), `notes`, `jobPostingUrl`. Implement backend search, status filter, date sorting, and Spring Data `Pageable` pagination. |
| **FEATURE B: Resume Management** | ❌ None | Add Apache PDFBox dependency. Build file validation (mime-type, size, content verification). Extract raw text from PDF. Manage resume metadata (file name, version number, upload timestamp, extracted text, storage path outside web root). Provide endpoints for upload, listing, active version selection, and deletion. |
| **FEATURE C: AI Resume Matcher** | ❌ None | Build dual-engine matcher: 1) Deterministic Java skill extractor & matching algorithm (skills matched, skills missing, transparent overlap score). 2) Gemini AI semantic analysis for context, depth of experience, and concrete improvement suggestions. Return structured JSON with clear disclaimer that percentages are estimates. |
| **FEATURE D: AI Interview Preparation** | ❌ None | Build interview prep engine with prompts for: 1) Job description-specific questions, 2) Core Java questions, 3) Spring Boot questions, 4) SQL & DBMS questions, 5) DSA questions. Include suggested model answers, bookmarking/saving favorite questions, and user preparation tracking. |
| **FEATURE E: Interview Management** | ❌ None | Create `Interview` entity and endpoints: schedule interview, round designation (Technical, Behavioral, System Design, HR), date & time (`LocalDateTime`), interviewer details, preparation notes, follow-up reminders, upcoming interviews query, and past interview history. |
| **FEATURE F: Advanced Dashboard** | ⚠️ Partial (fake client counts) | Create `/api/dashboard/stats` backend endpoint returning: total applications, breakdown by status (`Applied`, `Shortlisted`, `Interview`, `Offered`, `Rejected`, `Withdrawn`), interview conversion rate (`%`), monthly application trends (grouped by month/year), and upcoming scheduled interviews. |
| **Unified API Response Standard** | ❌ None | Standardize API responses using `ApiResponse<T>` with timestamp, status code, success flag, data payload, and structured validation errors. |
| **Comprehensive Test Suite** | ❌ 1 failing test | Add JUnit 5 + Mockito unit & integration tests covering authentication, application CRUD, user isolation, resume upload & parsing, AI response handling, interview scheduling, and dashboard metrics. |

---

## 7. Recommended Implementation Order (Phased Plan)

To follow the mandatory workflow and ensure zero disruption to working functionality:

```mermaid
flowchart TD
    P1["Phase 1: Codebase Audit & System Setup<br/>(COMPLETED)"] --> P2["Phase 2: Fix Existing Issues & Stabilize<br/>(Configs, JWT, Security, Exceptions, H2 Tests)"]
    P2 --> P3["Phase 3: Advanced Job Application Management<br/>(Extended Entity, Enums, Pagination, Search, Filtering)"]
    P3 --> P4["Phase 4: Resume Management Module<br/>(PDFBox, Upload Validation, Secure Storage, Text Extraction)"]
    P4 --> P5["Phase 5: AI Resume Matcher<br/>(Java Skill Matcher + Gemini Semantic Matcher, Structured DTOs)"]
    P5 --> P6["Phase 6: AI Interview Preparation<br/>(Question Generators for Java/Spring/SQL/DSA, Bookmarks)"]
    P6 --> P7["Phase 7: Interview Management Module<br/>(Scheduling, Rounds, Upcoming/History Tracking)"]
    P7 --> P8["Phase 8: Advanced Dashboard & Full Frontend<br/>(ApplyWise AI Branding, Analytics, Metrics, Modals, Responsive UI)"]
    P8 --> P9["Phase 9: Comprehensive Testing, Documentation & Final Audit<br/>(JUnit 5, Mockito, API Docs, Architecture, Schema, Walkthrough)"]
```

---

## 8. Exact Files That Will Need Modification

### 8.1 Backend Modifications & Additions

#### Configuration & Core Setup
- **`backend/pom.xml`** — [MODIFY] Add Apache PDFBox (`pdfbox`), H2 Database (`h2` test scope), Jackson Java 8 datatype (for LocalDate/LocalDateTime).
- **`backend/src/main/resources/application.yml`** — [NEW] Production and local development profile configuration with environment variable defaults.
- **`backend/src/test/resources/application-test.yml`** — [NEW] In-memory H2 configuration for hermetic unit and integration testing.
- **`backend/.mvn/wrapper/maven-wrapper.properties`** — [NEW] Restore standard Maven wrapper distribution settings.
- **`backend/src/main/java/com/jobtracker/backend/config/SecurityConfig.java`** — [MODIFY] Fix CORS origin, configure new secure endpoints, configure proper error handlers.

#### Models & Enums
- **`backend/src/main/java/com/jobtracker/backend/model/ApplicationStatus.java`** — [NEW] Enum: `APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`, `WITHDRAWN`.
- **`backend/src/main/java/com/jobtracker/backend/model/JobType.java`** — [NEW] Enum: `FULL_TIME`, `PART_TIME`, `CONTRACT`, `INTERNSHIP`, `REMOTE`.
- **`backend/src/main/java/com/jobtracker/backend/model/JobApplication.java`** — [MODIFY] Add `companyName`, `jobTitle`, `jobDescription`, `jobLocation`, `jobType`, `salaryRange`, `applicationDate`, `applicationDeadline`, `jobPostingUrl`, update status to enum, use `LocalDate`.
- **`backend/src/main/java/com/jobtracker/backend/model/Resume.java`** — [NEW] Entity for resume file metadata, storage location, extracted text, and active version flag.
- **`backend/src/main/java/com/jobtracker/backend/model/Interview.java`** — [NEW] Entity for interview scheduling, rounds, dates (`LocalDateTime`), status, notes.
- **`backend/src/main/java/com/jobtracker/backend/model/InterviewQuestion.java`** — [NEW] Entity for saved/bookmarked interview questions with category and difficulty.

#### Repositories
- **`backend/src/main/java/com/jobtracker/backend/repository/JobApplicationRepository.java`** — [MODIFY] Add `findByIdAndUserId`, paginated searches, filtering by status, and stats aggregations.
- **`backend/src/main/java/com/jobtracker/backend/repository/ResumeRepository.java`** — [NEW] Repository for resume metadata and active resume queries.
- **`backend/src/main/java/com/jobtracker/backend/repository/InterviewRepository.java`** — [NEW] Repository for scheduled interviews and upcoming queries.
- **`backend/src/main/java/com/jobtracker/backend/repository/InterviewQuestionRepository.java`** — [NEW] Repository for bookmarked interview questions.

#### DTOs & Validation
- **`backend/src/main/java/com/jobtracker/backend/dto/ApiResponse.java`** — [NEW] Generic unified API response wrapper.
- **`backend/src/main/java/com/jobtracker/backend/dto/RegisterRequest.java`** — [MODIFY] Add Jakarta validation annotations.
- **`backend/src/main/java/com/jobtracker/backend/dto/LoginRequest.java`** — [MODIFY] Add Jakarta validation annotations.
- **`backend/src/main/java/com/jobtracker/backend/dto/ApplicationRequest.java`** — [MODIFY] Add comprehensive fields with Bean Validation.
- **`backend/src/main/java/com/jobtracker/backend/dto/ApplicationResponse.java`** — [MODIFY] Include extended fields, formatted dates, status enums.
- **`backend/src/main/java/com/jobtracker/backend/dto/ResumeResponse.java`** — [NEW] DTO for resume metadata.
- **`backend/src/main/java/com/jobtracker/backend/dto/ResumeMatchRequest.java`** — [NEW] DTO accepting resume ID/text and job description.
- **`backend/src/main/java/com/jobtracker/backend/dto/ResumeMatchResponse.java`** — [NEW] DTO for match percentage, matched skills, missing skills, suggestions.
- **`backend/src/main/java/com/jobtracker/backend/dto/InterviewRequest.java`** / **`InterviewResponse.java`** — [NEW] DTOs for interview management.
- **`backend/src/main/java/com/jobtracker/backend/dto/DashboardStatsResponse.java`** — [NEW] DTO for backend-calculated dashboard statistics.
- **`backend/src/main/java/com/jobtracker/backend/dto/QuestionGenerateRequest.java`** / **`InterviewQuestionDTO.java`** — [NEW] DTOs for interview preparation.

#### Services
- **`backend/src/main/java/com/jobtracker/backend/service/AuthService.java`** — [MODIFY] Add `@Transactional`, custom exceptions, user profile fetching.
- **`backend/src/main/java/com/jobtracker/backend/service/ApplicationService.java`** — [MODIFY] Add `@Transactional`, search/filter/pagination, tenant-safe queries.
- **`backend/src/main/java/com/jobtracker/backend/service/ResumeService.java`** — [NEW] PDF validation, PDFBox text extraction, safe file storage outside web root.
- **`backend/src/main/java/com/jobtracker/backend/service/AiService.java`** — [MODIFY] Add Gemini structured match generation, timeout configurations, rate limit handling.
- **`backend/src/main/java/com/jobtracker/backend/service/SkillMatchingService.java`** — [NEW] Transparent Java-based skill extraction and algorithmic match scoring.
- **`backend/src/main/java/com/jobtracker/backend/service/InterviewService.java`** — [NEW] Scheduling, rounds, upcoming interview queries.
- **`backend/src/main/java/com/jobtracker/backend/service/InterviewPrepService.java`** — [NEW] Category-based question generation and bookmark management.
- **`backend/src/main/java/com/jobtracker/backend/service/DashboardService.java`** — [NEW] High-performance statistical calculations and monthly trends.

#### Controllers & Exceptions
- **`backend/src/main/java/com/jobtracker/backend/controller/AuthController.java`** — [MODIFY] Add `@Valid`, profile endpoint.
- **`backend/src/main/java/com/jobtracker/backend/controller/ApplicationController.java`** — [MODIFY] Add `@Valid`, pagination parameters, status filtering, search.
- **`backend/src/main/java/com/jobtracker/backend/controller/ResumeController.java`** — [NEW] Resume upload, download, delete, list.
- **`backend/src/main/java/com/jobtracker/backend/controller/AiController.java`** — [MODIFY] Add resume matching and interview question generation endpoints.
- **`backend/src/main/java/com/jobtracker/backend/controller/InterviewController.java`** — [NEW] Schedule, update, list interviews.
- **`backend/src/main/java/com/jobtracker/backend/controller/DashboardController.java`** — [NEW] Aggregate stats endpoint.
- **`backend/src/main/java/com/jobtracker/backend/exception/GlobalExceptionHandler.java`** — [MODIFY] Custom exception handling, validation error mapping, HTTP 400/401/403/404/500 discrimination.
- **`backend/src/main/java/com/jobtracker/backend/exception/ResourceNotFoundException.java`** — [NEW] 404 handler.
- **`backend/src/main/java/com/jobtracker/backend/exception/UnauthorizedException.java`** — [NEW] 403 handler.

#### Security
- **`backend/src/main/java/com/jobtracker/backend/security/JwtService.java`** — [MODIFY] Fix key generation, secure minimum 256-bit key.
- **`backend/src/main/java/com/jobtracker/backend/security/JwtAuthFilter.java`** — [MODIFY] Try-catch block preventing 500 crashes on expired tokens.

#### Tests
- **`backend/src/test/java/com/jobtracker/backend/AuthServiceTest.java`** — [NEW] Unit tests for authentication.
- **`backend/src/test/java/com/jobtracker/backend/ApplicationServiceTest.java`** — [NEW] Unit tests for CRUD and user isolation.
- **`backend/src/test/java/com/jobtracker/backend/ResumeServiceTest.java`** — [NEW] PDF validation and text extraction tests.
- **`backend/src/test/java/com/jobtracker/backend/SkillMatchingServiceTest.java`** — [NEW] Deterministic algorithmic matching tests.
- **`backend/src/test/java/com/jobtracker/backend/DashboardServiceTest.java`** — [NEW] Metrics calculation tests.

---

### 8.2 Frontend Modifications & Additions

#### Core & Context
- **`frontend/src/context/AuthContext.jsx`** — [MODIFY] Store user profile info (`name`, `email`) alongside token.
- **`frontend/src/components/Navbar.jsx`** — [MODIFY] ApplyWise AI branding, responsive mobile toggle, links to all new modules (Resumes, AI Matcher, Interview Prep, Interviews), user profile display.
- **`frontend/src/App.jsx`** — [MODIFY] Add routes for Resumes, Matcher, Interview Prep, Interviews, and Profile.

#### API Layer
- **`frontend/src/api/resumes.js`** — [NEW] Upload, list, delete resumes.
- **`frontend/src/api/ai.js`** — [MODIFY] Add matchResume, generateQuestions.
- **`frontend/src/api/interviews.js`** — [NEW] Schedule, update, delete interviews.
- **`frontend/src/api/dashboard.js`** — [NEW] Fetch backend-computed stats.

#### Pages & Components
- **`frontend/src/pages/DashboardPage.jsx`** — [MODIFY] Connect to `/api/dashboard/stats`, display conversion rates, upcoming interviews, fix `console.err` bug.
- **`frontend/src/pages/ApplicationsPage.jsx`** — [MODIFY] Remove hardcoded `SAMPLE_DATA`, add search bar, status dropdown, sorting, pagination, and expanded fields.
- **`frontend/src/components/AddApplicationModal.jsx`** & **`EditApplicationModal.jsx`** — [MODIFY] Support new fields (job description, location, job type, salary, deadlines, URLs).
- **`frontend/src/pages/ResumesPage.jsx`** — [NEW] Drag-and-drop PDF upload, resume versions list, text preview, delete.
- **`frontend/src/pages/ResumeMatcherPage.jsx`** — [NEW] Side-by-side resume selector + job description input, match percentage gauge, matched vs missing skills, AI recommendations.
- **`frontend/src/pages/InterviewPrepPage.jsx`** — [NEW] Category selector (Java, Spring Boot, SQL, DSA, Custom Job Description), interactive question cards, suggested answers toggle, bookmarking.
- **`frontend/src/pages/InterviewsPage.jsx`** — [NEW] Upcoming and past interviews schedule, round tracking, calendar/timeline view.
- **`frontend/src/pages/ProfilePage.jsx`** — [NEW] User profile details, stats summary, security settings.

---

## 9. Conclusion & Phase 1 Sign-Off

The codebase audit is complete. No application source code has been modified in Phase 1.

**Immediate next step upon your approval:**
Begin **Phase 2: Fix existing issues and stabilize the application** (restore Maven wrapper, create `application.yml` and test profile, fix JWT signing key and filter exception handling, implement standard `ApiResponse` and custom exception hierarchy, and ensure `mvn test` passes completely).
