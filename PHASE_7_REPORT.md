# APPLYWISE AI – PHASE 7 REPORT: INTERVIEW MANAGEMENT (FEATURE E)

**Status:** Completed & Fully Tested
**Date:** November 2026
**Module:** `com.jobtracker.backend` & `frontend/src/pages/InterviewsPage.jsx`

---

## 1. Executive Summary

Phase 7 introduces **Interview Management (Feature E)** to ApplyWise AI. This module empowers job seekers to manage the entire interview pipeline across multiple rounds (HR screening, technical interviews, system design assessments, behavioral evaluations, and final partner rounds). It features seamless synchronization with the job applications table, meeting link storage, pre-interview note-taking, and post-interview reflections with 1-to-5 star self-performance ratings.

---

## 2. Key Architecture Decisions & Components

### 2.1 Domain Enums & Model
- **`InterviewType`**: Enums for `HR_SCREENING`, `TECHNICAL`, `SYSTEM_DESIGN`, `BEHAVIORAL`, `ONLINE_ASSESSMENT`, and `FINAL_ROUND` with custom display name serializers and case-insensitive deserializers.
- **`InterviewStatus`**: Lifecycle states `SCHEDULED`, `COMPLETED`, `RESCHEDULED`, and `CANCELLED`.
- **`Interview` JPA Entity**:
  - `user`: Foreign key with strict multi-tenant isolation.
  - `jobApplication`: Optional foreign key linking an interview to a specific tracked job application.
  - `companyName` & `jobRole`: Explicit company and role fields.
  - `interviewDate`: `LocalDateTime` representing the interview date and time.
  - `location`: Stores meeting links (Google Meet, Zoom, Teams) or on-site addresses.
  - `interviewerNames`: Names and titles of interviewers.
  - `notes`: Pre-interview preparation notes, questions to ask, architectural diagrams to review.
  - `feedback`: Post-interview reflections, topics covered, areas of improvement.
  - `rating`: 1–5 candidate self-performance rating.
  - Audit fields: `createdAt` and `updatedAt`.

### 2.2 Smart Application Pipeline Synchronization
- When a candidate schedules an interview linked to an existing application that is currently in `APPLIED` or `SHORTLISTED` status, `InterviewService` automatically advances the application's status to `INTERVIEW`. This ensures the application status pipeline stays synchronized without requiring manual updates.

### 2.3 REST Endpoints (`/api/interviews/**`)
- `POST /api/interviews`: Schedule a new interview round.
- `GET /api/interviews`: Retrieve user interviews with optional filters (`upcoming=true/false`, `status=...`).
- `GET /api/interviews/{id}`: Fetch single interview with tenant verification.
- `PUT /api/interviews/{id}`: Update interview details, date, or linked application.
- `PATCH /api/interviews/{id}/status`: Fast status transition, reflection feedback, and performance rating update.
- `DELETE /api/interviews/{id}`: Remove interview record.

### 2.4 Frontend Implementation
- **`frontend/src/api/interviews.js`**: Complete Axios client covering all interview endpoints.
- **`frontend/src/pages/InterviewsPage.jsx`**:
  - **Tabs**: "Upcoming Rounds", "Past & Completed", and "All Interviews".
  - **Schedule Modal**: Application selector, company and role inputs, datetime picker, meeting link field, interviewer names, and notes.
  - **Reflection Modal**: 1-to-5 star visual rating selector, status change dropdown, and reflection notes textarea.
  - **Quick Prep Shortcut**: Direct link from an interview card to `/interview-prep?applicationId=xyz` to practice questions specifically tailored to that role.
- **Navigation**: Registered `/interviews` in `App.jsx` and added link to `Navbar.jsx`.

---

## 3. Verification & Test Results
- Unit Tests: `InterviewServiceTest` (10 tests passing).
- Integration Tests: `InterviewControllerIntegrationTest` (7 tests passing).
- Cascade / Teardown Safety: Updated all other integration test suites to clean `interviews` table before deleting parent records.
