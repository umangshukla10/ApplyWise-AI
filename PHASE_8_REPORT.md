# APPLYWISE AI – PHASE 8 REPORT: ADVANCED ANALYTICS DASHBOARD (FEATURE F)

**Status:** Completed & Fully Tested
**Date:** November 2026
**Module:** `com.jobtracker.backend` & `frontend/src/pages/DashboardPage.jsx`

---

## 1. Executive Summary

Phase 8 implements the **Advanced Analytics Dashboard & Real-Time Metrics (Feature F)**. The dashboard aggregates candidate data across all previously built subsystems into a single control center: total applications, conversion funnels (Interview Rate and Offer Rate), active resume status and versioning, upcoming scheduled interview rounds with direct practice links, and AI study prep topic mastery percentages.

---

## 2. Key Architecture Decisions & Components

### 2.1 Backend Data Aggregation & Calculations
- **`DashboardStatsResponse` DTO**:
  - `totalApplications`: Total applications tracked by the authenticated user.
  - `applicationsByStatus`: Map of application counts by status (`APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`, `WITHDRAWN`).
  - `interviewRate`: Percentage of applications that advanced to `INTERVIEW` or `OFFERED` stage (`(interview + offered) / total * 100`).
  - `offerRate`: Percentage of applications resulting in formal job offers (`offered / total * 100`).
  - `totalResumes`, `activeResumeFileName`, `activeResumeVersion`: Current active resume version and status.
  - `upcomingInterviewsCount` & `upcomingInterviews`: Count and preview of the next 5 upcoming interview rounds ordered by interview date ascending.
  - `totalSavedQuestions`, `masteredQuestionsCount`, `questionMasteryPercentage`: Quantitative metrics reflecting interview readiness.
  - `recentApplications`: The 5 most recent application submissions with company, role, status, and application date.
- **`DashboardService`**: Pure read-only aggregation service executing non-blocking JPA count and pagination queries with strict tenant isolation.
- **`DashboardController` (`GET /api/dashboard/stats`)**: Delivers authenticated metrics payload formatted using standard `ApiResponse<DashboardStatsResponse>`.

### 2.2 Frontend Implementation
- **`frontend/src/api/dashboard.js`**: `getDashboardStats()` calling `GET /api/dashboard/stats`.
- **`frontend/src/pages/DashboardPage.jsx`**:
  - **KPI Cards Grid**: 5 high-impact cards with live percentage badges (Total Applications, Interview Rate, Offer Rate, Active Resume Version, Study Mastery).
  - **Application Funnel Pipeline**: Visual breakdown showing candidate distribution across all stages.
  - **Upcoming Interviews Widget**: Displays next scheduled rounds with date, time, interview type, and instant "Practice Questions" shortcut directly navigating to role-customized interview prep.
  - **AI Tools Quick Access**: Direct links to AI Resume Matcher, Resume Management, Interview Preparation, and the Job Applications table.
  - **Recent Activity Table**: Real-time log of recently submitted applications.

---

## 3. Verification & Test Results
- Integration Tests: `DashboardControllerIntegrationTest` (2 tests passing).
- Validated multi-tenant isolation, conversion rates math, and null-safe handling when candidates have zero applications or resumes.
