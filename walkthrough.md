# ApplyWise AI – Master Development Walkthrough

This document records the end-to-end development history and architectural evolution of **ApplyWise AI – Smart Job Application & Career Assistant** (evolved from `job-tracker-dev`).

---

## 1. Project Overview & Architectural Journey

ApplyWise AI is an enterprise-grade career management platform built with:
- **Backend:** Java 21 LTS, Spring Boot 3.5.0, Spring Data JPA, Spring Security, JWT (HS256 256-bit), Apache PDFBox 3.0.4.
- **AI Integration:** Pure Java algorithmic skill matching engine + Google Gemini 2.5 Flash generative AI with resilient circuit-breaker fallbacks.
- **Frontend:** React 19, Vite, Tailwind CSS, Axios, React Router.
- **Database:** PostgreSQL (production), H2 in-memory (testing).

---

## 2. Phase-by-Phase Walkthrough

### Phase 1: Codebase Audit & System Setup
- **Audit Deliverable:** [PROJECT_AUDIT.md](./PROJECT_AUDIT.md)
- Inspected the initial baseline codebase and identified 13 critical bugs and architectural gaps, including broken HMAC-SHA Base64 key derivation in `JwtService`, uncaught JWT exceptions in `JwtAuthFilter` causing 500 errors, syntax errors in React error handling (`console.err`), and missing bean validation.

### Phase 2: Stabilization & Security Hardening
- **Phase Report:** [PHASE_2_REPORT.md](./PHASE_2_REPORT.md)
- Configured clean multi-profile architecture with `application.yml` and hermetic `application-test.yml`.
- Standardized JWT security: minimum 256-bit cryptographically secure HS256 secret keys, handling expired or malformed tokens with structured HTTP 401 JSON envelopes (`ApiResponse<Void>`).
- Implemented global exception handling hierarchy (`ResourceNotFoundException`, `UnauthorizedException`, `BadRequestException`).
- Verified 34 passing tests.

### Phase 3: Advanced Job Application Tracking (Feature A)
- **Phase Report:** [PHASE_3_REPORT.md](./PHASE_3_REPORT.md)
- Extended `JobApplication` entity with 11 domain fields: `companyName`, `jobRole`, `jobDescription`, `location`, `jobType`, `salaryRange`, `applicationDate`, `applicationDeadline`, `status`, `jobUrl`, and `notes`.
- Created domain enums `ApplicationStatus` (`APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`, `WITHDRAWN`) and `JobType`.
- Implemented full-text search, multi-field filtering, server-side pagination (`PagedResponse<T>`), and inline status change endpoints with strict multi-tenant isolation.
- Verified 44 passing tests.

### Phase 4: Resume Management & PDFBox Text Extraction (Feature B)
- **Phase Report:** [PHASE_4_REPORT.md](./PHASE_4_REPORT.md)
- Added Apache PDFBox 3.0.4 dependency (`org.apache.pdfbox:pdfbox:3.0.4`).
- Implemented multi-tier file validation: MIME verification (`application/pdf`), size limitation (10 MB), and magic bytes validation (`%PDF-`).
- Developed `ResumeService` for text stripping (`PDFTextStripper`), automatic word counting, secure filesystem storage outside web root (`uploads/resumes/{userId}/<UUID>.pdf`), version tracking, atomic activation, and safe file cleanup on deletion.
- Created `ResumeController` (`/api/resumes/**`) and frontend `ResumesPage.jsx`.
- Verified 64 passing tests.

### Phase 5: AI Resume Matcher (Feature C)
- **Phase Report:** [PHASE_5_REPORT.md](./PHASE_5_REPORT.md)
- Built pure Java deterministic keyword engine `SkillMatchingService` containing 60+ categorized technical skills, word-boundary regex, and synonym normalization (`k8s` -> `Kubernetes`, `postgres` -> `PostgreSQL`, `springboot` -> `Spring Boot`).
- Implemented dual-engine matching architecture:
  $$\text{Composite Match Score} = \text{round}(0.40 \times \text{Algorithmic} + 0.60 \times \text{Semantic})$$
- Added anti-hallucination prompt constraints, ethical AI disclaimer, and graceful circuit breaker fallback (`aiAssisted: false`) when Gemini is unconfigured or rate-limited.
- Upgraded `AiAdvisorPage.jsx` with match gauge, skill pills, and suggestions.
- Verified 77 passing tests.

### Phase 6: AI Interview Preparation & Study Bank (Feature D)
- **Phase Report:** [PHASE_6_REPORT.md](./PHASE_6_REPORT.md)
- Created `QuestionCategory` (`JAVA`, `SPRING_BOOT`, `SQL`, `SYSTEM_DESIGN`, `BEHAVIORAL`, `JOB_SPECIFIC`) and `QuestionDifficulty` (`JUNIOR`, `MID`, `SENIOR`).
- Created `SavedQuestion` JPA entity for candidate question bookmarking, personal study notes, and concept mastery tracking.
- Implemented `InterviewPrepService` with structured Gemini schema generation + rich offline curated question bank.
- Created `InterviewPrepPage.jsx` with generator controls and study progress statistics bar.
- Verified 95 passing tests.

### Phase 7: Interview Management & Smart Pipeline Sync (Feature E)
- **Phase Report:** [PHASE_7_REPORT.md](./PHASE_7_REPORT.md)
- Created `InterviewType` and `InterviewStatus` enums, plus `Interview` entity.
- Implemented smart pipeline synchronization: scheduling an interview round for an application in `APPLIED` or `SHORTLISTED` state automatically advances the application's status to `INTERVIEW`.
- Added meeting links, interviewer notes, post-round feedback reflections, and 1-to-5 star candidate self-ratings.
- Created `InterviewsPage.jsx` with Upcoming and Past tabs, schedule modal, and reflection modal.
- Verified 111 passing tests.

### Phase 8: Advanced Analytics Dashboard (Feature F)
- **Phase Report:** [PHASE_8_REPORT.md](./PHASE_8_REPORT.md)
- Built `DashboardService` calculating candidate conversion rates: **Interview Rate** (`(Interview + Offered) / Total`) and **Offer Rate** (`Offered / Total`).
- Created `DashboardPage.jsx` with 5 high-impact KPI cards, visual application pipeline distribution, upcoming interview cards with instant "Practice Questions" links, and quick tool navigation.
- Verified 113 passing tests.

### Phase 9: Production Readiness & Hardening
- Standardized PDF upload limits across backend, frontend, and documentation to 10 MB.
- Removed hardcoded production credentials and fallback secrets from `application.yml`.
- Created dedicated `application-dev.yml` for local development defaults.
- Hardened `JwtService` with defensive uninitialized key checks.
- Replaced all absolute local file links with relative links.
- Configured frontend production API URL with safe fallback.
- Added production Dockerfiles, Nginx configuration, and updated Docker Compose.
- Verified 100% test passage across all 16 test classes (114 tests).

---

## 3. Master Test Verification

All automated tests execute against an in-memory H2 database under `@ActiveProfiles("test")`:

```bash
cd backend
./mvnw clean test
```

### Surefire Test Report Summary:
- `BackendApplicationTests`: 1 test
- `AuthServiceTest`: 5 tests
- `JwtServiceTest`: 7 tests
- `ApplicationServiceTest`: 13 tests
- `ApplicationControllerIntegrationTest`: 5 tests
- `SecurityAndValidationIntegrationTest`: 6 tests
- `ResumeServiceTest`: 11 tests
- `ResumeControllerIntegrationTest`: 9 tests
- `SkillMatchingServiceTest`: 5 tests
- `AiServiceTest`: 12 tests
- `AiControllerIntegrationTest`: 4 tests
- `InterviewPrepServiceTest`: 10 tests
- `InterviewPrepControllerIntegrationTest`: 8 tests
- `InterviewServiceTest`: 9 tests
- `InterviewControllerIntegrationTest`: 7 tests
- `DashboardControllerIntegrationTest`: 2 tests

**Total: 114 Tests, 0 Failures, 0 Errors.**
