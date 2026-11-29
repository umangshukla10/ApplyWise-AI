# APPLYWISE AI – PHASE 6 REPORT: AI INTERVIEW PREPARATION (FEATURE D)

**Status:** Completed & Fully Tested
**Date:** November 2026
**Module:** `com.jobtracker.backend` & `frontend/src/pages/InterviewPrepPage.jsx`

---

## 1. Executive Summary

Phase 6 introduces **AI Interview Preparation (Feature D)** to ApplyWise AI. This module bridges the critical gap between submitting job applications and clearing technical interviews. Candidates can generate targeted interview questions categorized by domain and seniority level, review structured model answers with key evaluation criteria, bookmark questions into their personal study bank, record personal notes, and track mastery progress toward their upcoming interview rounds.

---

## 2. Key Architectural Decisions & Components

### 2.1 Domain Enums & Model
- **`QuestionCategory`**: Supported domains include `JAVA` (Core & JVM), `SPRING_BOOT` (Enterprise & Microservices), `SQL` (RDBMS & Queries), `SYSTEM_DESIGN` (Architecture & Scalability), `BEHAVIORAL` (STAR methodology), and `JOB_SPECIFIC` (Application context-driven).
- **`QuestionDifficulty`**: Graduated seniority levels `JUNIOR` (0-2 YOE), `MID` (2-5 YOE), and `SENIOR` (5+ YOE).
- **`SavedQuestion` Entity**:
  - `user`: Many-to-one relationship with strict tenant isolation.
  - `jobApplication`: Optional foreign key linking questions to specific targeted job applications.
  - `question`: Full interview prompt text.
  - `category` & `difficulty`: Categorization enums stored as strings.
  - `expectedKeyPoints`: Newline-delimited evaluation criteria.
  - `sampleAnswer`: Detailed model answer with code or structured reasoning.
  - `explanation`: Architectural or conceptual breakdown.
  - `userNotes`: Personal study notes and memory triggers.
  - `isBookmarked` & `isMastered`: Flags enabling candidate study progress tracking.

### 2.2 Dual-Path Generation Architecture
- **Dynamic Gemini Generation**: If `gemini.api.key` is configured, constructs a prompt enforcing a strict JSON array schema with `question`, `category`, `difficulty`, `expectedKeyPoints`, `sampleAnswer`, and `explanation`.
- **Zero-Failure Curated Fallback Bank**: If the Gemini API key is missing, rate-limited (HTTP 429), times out, or returns invalid syntax, the service automatically serves questions from an in-memory curated bank containing battle-tested Java, Spring Boot, SQL, and System Design interview questions.
- **Tenant Isolation**: All saved questions, updates, and study statistics queries are filtered by authenticated `user.getId()`.

### 2.3 REST Endpoints (`/api/interview-prep/**`)
- `POST /api/interview-prep/generate`: Generate questions by category, seniority, and optional job context.
- `POST /api/interview-prep/questions`: Bookmark a question into the candidate study bank.
- `GET /api/interview-prep/questions`: Retrieve bookmarked questions with optional category or mastery filters.
- `PATCH /api/interview-prep/questions/{id}`: Update question mastery flag or personal study notes.
- `DELETE /api/interview-prep/questions/{id}`: Remove a question from the study bank.
- `GET /api/interview-prep/stats`: Fetch real-time candidate study metrics (total saved, mastered count, needs practice count, mastery percentage).

### 2.4 Frontend Implementation
- **`frontend/src/api/interviewPrep.js`**: Axios client wrapping all interview preparation endpoints.
- **`frontend/src/pages/InterviewPrepPage.jsx`**:
  - **Tab 1: Question Generator**: Interactive topic pills, difficulty selector, question count toggle, optional job application dropdown, animated loading state, and expandable question cards with model answers and evaluation rubrics.
  - **Tab 2: Study Bank & Mastery Tracker**: Real-time progress bar showing mastery percentage, metric cards for total/mastered/needs-practice, category filtering, mastery toggles, and inline study notes editor.
- **Navigation**: Registered `/interview-prep` route in `App.jsx` and added link to `Navbar.jsx`.

---

## 3. Verification & Test Results
- Unit Tests: `InterviewPrepServiceTest` (10 tests passing).
- Integration Tests: `InterviewPrepControllerIntegrationTest` (8 tests passing).
- Total Automated Test Count: 95 passing tests across the entire application suite.
