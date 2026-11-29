# ApplyWise AI – Phase 5: AI Resume Matcher (Feature C) Report

## 1. Executive Summary

| Phase | Status | Test Coverage | Changes Implemented |
|---|---|---|---|
| **Phase 5: AI Resume Matcher (Feature C)** | **COMPLETED & VERIFIED** | **77 / 77 Tests Passing (100%)** | Dual-Engine matching (Java `SkillMatchingService` + Gemini AI semantic analysis), structured JSON response modeling, fallback resilience, `POST /api/ai/match`, tabbed interactive `AiAdvisorPage`, direct "⚡ AI Match" links from Applications. |

In Phase 5, we designed and built the complete **AI Resume Matcher (Feature C)** module for **ApplyWise AI – Smart Job Application & Career Assistant**. This feature empowers job seekers to evaluate their uploaded resumes (from Phase 4) against targeted job applications or arbitrary job descriptions, calculating both keyword overlap and semantic relevance with full transparency.

---

## 2. Dual-Engine Architecture & Design Highlights

```
                           ┌───────────────────────────────┐
                           │ Candidate Resume (Extracted)  │
                           └───────────────┬───────────────┘
                                           │
                                           ▼
                      ┌─────────────────────────────────────────┐
                      │    Dual-Engine Match Coordinator        │
                      │             (AiService)                 │
                      └────────────┬───────────────┬────────────┘
                                   │               │
            ┌──────────────────────┘               └──────────────────────┐
            ▼                                                             ▼
┌───────────────────────────────┐                         ┌───────────────────────────────┐
│       Engine 1 (Java)         │                         │       Engine 2 (Gemini AI)    │
│    SkillMatchingService       │                         │       Semantic Evaluation     │
├───────────────────────────────┤                         ├───────────────────────────────┤
│ • Deterministic keyword match │                         │ • Structured JSON schema      │
│ • Synonym normalization       │                         │ • Context & experience depth  │
│ • Matched & missing skills    │                         │ • Actionable resume tips      │
│ • 40% Weight in Final Score   │                         │ • 60% Weight in Final Score   │
└───────────────┬───────────────┘                         └───────────────┬───────────────┘
                │                                                         │
                └──────────────────────────┬──────────────────────────────┘
                                           │
                                           ▼
                           ┌───────────────────────────────┐
                           │      ResumeMatchResponse      │
                           │  • Composite Score (0-100%)   │
                           │  • Matched & Missing Skills   │
                           │  • Experience Relevance       │
                           │  • Actionable Improvements    │
                           │  • Ethical AI Disclaimer      │
                           │  • aiAssisted Flag            │
                           └───────────────────────────────┘
```

### A. Engine 1: Deterministic Java Skill Extraction (`SkillMatchingService`)
- **Comprehensive Taxonomy:** Covers 60+ core competencies across Languages (Java, Python, TypeScript, Go...), Frameworks (Spring Boot, Spring Security, Hibernate, React...), Databases (PostgreSQL, Redis, MongoDB...), Cloud & DevOps (Docker, Kubernetes, AWS...), and Architecture (Microservices, REST, Kafka, Clean Architecture).
- **Synonym & Acronym Normalization:** Normalizes variations (e.g. `k8s` $\rightarrow$ `Kubernetes`, `postgres` $\rightarrow$ `PostgreSQL`, `springboot` $\rightarrow$ `Spring Boot`, `js` $\rightarrow$ `JavaScript`).
- **Word-Boundary Matching:** Uses compiled regex (`\bjava\b(?!script)`) to avoid false positives (e.g. "Java" matching "JavaScript").
- **Transparent Mathematical Overlap:**
  $$\text{Algorithmic Score} = \frac{|S_{\text{Job}} \cap S_{\text{Resume}}|}{|S_{\text{Job}}|} \times 100$$

### B. Engine 2: Google Gemini AI Semantic Evaluation
- **Contextual Depth:** Evaluates years of experience, project scope, and architectural complexity that simple keyword matching cannot capture.
- **Strict JSON Contract:** Enforces a rigid JSON output schema with zero conversational filler.
- **Resilient JSON Parsing:** Automated parser cleans markdown code blocks (` ```json ... ``` `) and maps response properties into `ResumeMatchResponse`.
- **Composite Score Formula:**
  $$\text{Composite Match Percentage} = \text{round}(0.40 \times \text{Algorithmic Score} + 0.60 \times \text{Semantic Score})$$

### C. Fault Tolerance & Zero-Breakage Fallback
- If the Gemini API key is unconfigured, or if the API exceeds rate limits (HTTP 429) or times out (10s), the service **does not crash or show an error to the candidate**.
- Instead, it smoothly falls back to the deterministic Java algorithmic engine, returning the keyword score with `aiAssisted: false` and standard best-practice suggestions based on missing skills.

### D. Ethical AI & Anti-Hallucination
- Prompt explicitly instructs: *"Do NOT invent qualifications or assume skills not clearly demonstrated in the candidate resume."*
- Every response payload includes a mandatory disclaimer:
  > *"Match percentages are algorithmic estimates to assist your preparation, not automated hiring decisions or recruiter guarantees."*

---

## 3. REST API Endpoints

| Method | Endpoint | Request Body | Description |
|---|---|---|---|
| `POST` | `/api/ai/match` | `{ applicationId, resumeId, jobDescription, resumeText }` | Feature C: Dual-engine resume match analysis returning composite score, skill pills, and suggestions. |
| `POST` | `/api/ai/resume-tips` | `{ jobDescription }` | Backward-compatible quick 5 resume tips generator. |

---

## 4. Frontend Experience

### A. AiAdvisorPage (`frontend/src/pages/AiAdvisorPage.jsx`)
- **Tabbed Interface:** Seamlessly toggles between "AI Resume Matcher (Feature C)" and "Quick Resume Tips".
- **Application Selector:** Allows selecting any saved job application from a dropdown (auto-filling company, role, and JD) or entering a custom job description.
- **Active Resume Indicator:** Displays the user's active resume name, version badge (`v1 Active`), and word count with a direct shortcut to `/resumes`.
- **Match Score Gauge:** Color-coded visual score gauge (Green $\ge 80\%$, Blue 60–79%, Amber 40–59%, Red $< 40\%$).
- **Dual Score Breakdown:** Displays Algorithmic Keyword Overlap (40%) vs Semantic Context (60%).
- **Interactive Skill Pills:** Green badges (`✓ Java`, `✓ Spring Boot`) for matched competencies and amber/red badges (`! Kubernetes`, `! AWS`) for missing skills.
- **Experience Relevance Analysis:** Qualitative narrative on candidate alignment with position requirements.
- **Numbered Improvement Tips:** Actionable recommendations on tailoring the resume for the specific job.
- **Prominent Ethical Disclaimer:** Transparent notice that scores are preparation guides.

### B. ApplicationsPage & Details Modal Integration
- Added direct `⚡ Match` action link on application table rows in [ApplicationsPage.jsx](frontend/src/pages/ApplicationsPage.jsx).
- Added `⚡ AI Match` button in [ApplicationDetailsModal.jsx](frontend/src/components/ApplicationDetailsModal.jsx) linking directly to `/ai-advisor?applicationId={id}`.

---

## 5. Verification and Test Results

Executed complete clean test suite (`./mvnw clean test`):

```text
[INFO] Running com.jobtracker.backend.BackendApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.SkillMatchingServiceTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.SecurityAndValidationIntegrationTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ResumeControllerIntegrationTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ApplicationControllerIntegrationTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.AiControllerIntegrationTest
[INFO] Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.AuthServiceTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.JwtServiceTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ApplicationServiceTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ResumeServiceTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.AiServiceTest
[INFO] Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] Results:
[INFO] Tests run: 77, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

Packaging verified:
`backend-0.0.1-SNAPSHOT.jar` built successfully with zero errors.

---

## 6. Files Created and Modified

### Created Files:
1. `backend/src/main/java/com/jobtracker/backend/service/SkillMatchingService.java`
2. `backend/src/main/java/com/jobtracker/backend/dto/ResumeMatchRequest.java`
3. `backend/src/main/java/com/jobtracker/backend/dto/ResumeMatchResponse.java`
4. `backend/src/test/java/com/jobtracker/backend/SkillMatchingServiceTest.java`
5. `backend/src/test/java/com/jobtracker/backend/AiControllerIntegrationTest.java`
6. `PHASE_5_REPORT.md`

### Modified Files:
1. `backend/src/main/java/com/jobtracker/backend/service/AiService.java` – Added `matchResume`, prompt construction, structured JSON parsing, and algorithmic fallback.
2. `backend/src/main/java/com/jobtracker/backend/controller/AiController.java` – Added `POST /api/ai/match` endpoint.
3. `backend/src/test/java/com/jobtracker/backend/AiServiceTest.java` – Added unit tests for dual-engine matching, JSON parsing, rate limit fallback, and missing key handling.
4. `frontend/src/api/ai.js` – Added `matchResume(data)` method.
5. `frontend/src/pages/AiAdvisorPage.jsx` – Upgraded to full tabbed AI Career Advisor with score gauge, skill pills, and suggestions.
6. `frontend/src/pages/ApplicationsPage.jsx` – Added `⚡ Match` table row action.
7. `frontend/src/components/ApplicationDetailsModal.jsx` – Added `⚡ AI Match` button.

---

## 7. Next Step: Phase 6 – AI Interview Preparation (Feature D)

Upon approval, Phase 6 will implement the **AI Interview Preparation** module:
- Generate role-specific and tech-stack interview questions (Java, Spring Boot, SQL, Microservices, System Design, Behavioral).
- Answer evaluation & guidance.
- Question bookmarking and preparation tracker.
