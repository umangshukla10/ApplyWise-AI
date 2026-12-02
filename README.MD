# ApplyWise AI – Smart Job Application & Career Assistant

[![Java 21](https://img.shields.io/badge/Java-21%20LTS-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.0-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Spring Security](https://img.shields.io/badge/Spring%20Security-JWT-blue.svg)](https://spring.io/projects/spring-security)
[![React 19](https://img.shields.io/badge/React-19-61dafb.svg)](https://react.dev/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind-CSS-38bdf8.svg)](https://tailwindcss.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-blue.svg)](https://www.postgresql.org/)
[![Apache PDFBox](https://img.shields.io/badge/Apache%20PDFBox-3.0.4-red.svg)](https://pdfbox.apache.org/)
[![Tests](https://img.shields.io/badge/Automated%20Tests-113%20Passing-success.svg)](#testing)

**ApplyWise AI** is an intelligent, full-stack career platform designed to help software engineers and technical professionals track job applications, manage resume versions with automated PDF text extraction, evaluate resume-to-job match scores using dual-engine AI, prepare for technical interview rounds with topic mastery tracking, and visualize job hunt progress with real-time conversion analytics.

Live - https://applywise-ai-phi.vercel.app/

---

## 🌟 Key Features

### 📋 Feature A: Advanced Job Application Tracking
- Track applications across all pipeline stages: `Applied`, `Shortlisted`, `Interview`, `Offered`, `Rejected`, `Withdrawn`.
- Filter by status or job type (`Full-time`, `Contract`, `Remote`, `Internship`).
- Search keywords across company name, job role, and full descriptions.
- Server-side sorting, pagination (`PagedResponse<T>`), and inline status change buttons.
- Strict multi-tenant data isolation.

### 📄 Feature B: Resume Management & PDF Text Extraction
- Upload and manage multiple resume versions.
- Multi-tier validation: MIME type (`application/pdf`), file size limit (10MB), and PDF magic bytes (`%PDF-`) verification.
- In-memory text extraction using **Apache PDFBox 3.0.4** (`Loader.loadPDF` & `PDFTextStripper`).
- Automatic word count calculation and secure disk storage outside public web roots (`uploads/resumes/{userId}/<UUID>.pdf`).
- Version tracking with atomic active resume promotion and safe disk cleanup on deletion.

### ⚡ Feature C: Dual-Engine AI Resume Matcher
- **Deterministic Java Keyword Engine**: 60+ technical skill definitions, word-boundary regex, and synonym normalization (`k8s` -> `Kubernetes`, `postgres` -> `PostgreSQL`, `reactjs` -> `React`).
- **Generative Semantic Engine**: Powered by Google Gemini 2.5 Flash to assess experience depth, seniority alignment, and role fit.
- **Weighted Match Score**: 40% algorithmic keyword score + 60% semantic evaluation.
- **Resilient Fallback**: Zero-failure fallback to pure Java algorithmic evaluation if the Gemini API key is missing, times out, or rate-limited.
- Displays matched skills, missing skills, concrete strengths, and suggestions.

### 🎯 Feature D: AI Interview Preparation & Mastery Tracker
- Generate tailored interview questions across categories: `Java Core`, `Spring Boot`, `SQL & Databases`, `System Design`, `Behavioral (STAR)`, and `Job Specific`.
- Select seniority level: `Junior`, `Mid-Level`, or `Senior`.
- Offline curated question bank fallback guaranteeing zero downtime.
- Model answers with comprehensive evaluation criteria.
- Candidate study bank: bookmark questions, record personal notes, and toggle topic mastery.
- Real-time study statistics and progress percentage gauge.

### 📅 Feature E: Multi-Round Interview Management
- Track scheduled interview rounds: `Technical`, `System Design`, `Behavioral`, `HR Screening`, `Online Assessment`, and `Final Round`.
- Store meeting links (Google Meet, Zoom, Teams) or office locations.
- **Smart Pipeline Synchronization**: Scheduling an interview round automatically advances the linked job application's status to `Interview`.
- Pre-interview preparation notes and post-interview reflections with a 1-to-5 star self-performance rating.
- Direct shortcut to launch role-targeted question prep from any interview card.

### 📊 Feature F: Candidate Control Center & Analytics Dashboard
- Holistic candidate dashboard summarizing all career activity.
- Conversion funnel metrics: **Interview Rate** (`(Interview + Offered) / Total`) and **Offer Rate** (`Offered / Total`).
- Visual application pipeline status distribution.
- Upcoming interview rounds widget with direct practice shortcuts.
- Quick navigation cards to all smart tools.
- Recent applications activity table with live status badges.

---

## 🏗️ Architecture & Technology Stack

| Layer | Technology |
|---|---|
| **Backend** | Java 21 LTS, Spring Boot 3.5.0, Spring Data JPA, Spring Security |
| **Authentication** | JWT (HS256 with 256-bit cryptographically secure key), BCrypt |
| **Database** | PostgreSQL (Production), H2 in-memory (Test Profile) |
| **Document Processing** | Apache PDFBox 3.0.4 |
| **AI Integration** | Google Gemini 2.5 Flash API + Pure Java Regex Keyword Engine |
| **Frontend** | React 19, Vite, React Router 7, Axios, Tailwind CSS |
| **Build & Tooling** | Maven 3.9+, Node.js 18+ |

For deep architectural documentation, see [ARCHITECTURE.md](./ARCHITECTURE.md).
For the complete relational schema and ERD, see [DATABASE_SCHEMA.md](./DATABASE_SCHEMA.md).
For the complete API specification, see [API_DOCUMENTATION.md](./API_DOCUMENTATION.md).
For the end-to-end development walkthrough, see [walkthrough.md](./walkthrough.md).

---

## 🚀 Getting Started

### 1. Prerequisites
- **JDK 21** or later (`java -version`)
- **Node.js 18+** and **npm** (`node -v`)
- **PostgreSQL** (optional for local dev; test profile uses H2)

### 2. Environment Variables

Create an `.env` file or export the following environment variables:

```bash
# Database (PostgreSQL)
export DB_URL="jdbc:postgresql://localhost:5432/jobtracker"
export DB_USERNAME="postgres"
export DB_PASSWORD="your_postgres_password"

# Security (Minimum 256-bit HS256 secret key: openssl rand -base64 32)
export JWT_SECRET="your-super-secret-jwt-key-must-be-at-least-256-bits-long-applywise-ai"

# Google Gemini AI (Optional - graceful offline fallback included)
export GEMINI_API_KEY="your-gemini-api-key"
```

### 3. Running the Backend

```bash
cd backend

# Build and run the Spring Boot application (defaults to 'dev' profile)
./mvnw spring-boot:run
```

The backend server will start on `http://localhost:8080`.

### 4. Running the Frontend

```bash
cd frontend

# Install dependencies
npm install

# Start Vite development server
npm run dev
```

The React frontend will be accessible on `http://localhost:5173`.

---

## 🧪 Testing

The backend includes a comprehensive, hermetic test suite with **114 passing tests** utilizing Spring Boot Test, MockMvc, and Mockito.

To run the entire test suite against the in-memory H2 database:

```bash
cd backend
./mvnw clean test
```

### Actual Maven Surefire Test Breakdown (16 Test Classes, 114 Tests):
- `BackendApplicationTests`: Spring Boot context load (1 test)
- `AuthServiceTest`: Authentication and user registration (5 tests)
- `JwtServiceTest`: JWT token generation, expiration, validation, and missing-secret guard (7 tests)
- `ApplicationServiceTest`: Application business logic, search, filter, and pagination (13 tests)
- `ApplicationControllerIntegrationTest`: MockMvc integration for `/api/applications` (5 tests)
- `SecurityAndValidationIntegrationTest`: Authentication failure, token expiration, validation handling (6 tests)
- `ResumeServiceTest`: Multi-tier PDF validation, text extraction, versioning, and activation (11 tests)
- `ResumeControllerIntegrationTest`: MockMvc integration for `/api/resumes` upload, download, and delete (9 tests)
- `SkillMatchingServiceTest`: Deterministic keyword engine, synonym normalization, skill extraction (5 tests)
- `AiServiceTest`: Deterministic skill matcher, score computation, and circuit breaker fallbacks (12 tests)
- `AiControllerIntegrationTest`: MockMvc integration for `/api/ai/match` and `/api/ai/resume-tips` (4 tests)
- `InterviewPrepServiceTest`: Question generation, curated bank fallback, bookmarking, and study stats (10 tests)
- `InterviewPrepControllerIntegrationTest`: MockMvc integration for `/api/interview-prep/**` (8 tests)
- `InterviewServiceTest`: Multi-round interview scheduling, application synchronization, and feedback (9 tests)
- `InterviewControllerIntegrationTest`: MockMvc integration for `/api/interviews/**` (7 tests)
- `DashboardControllerIntegrationTest`: Candidate analytics aggregation, conversion math, and multi-tenant verification (2 tests)

**Total: 114 Tests, 0 Failures, 0 Errors.**

---

## 📄 License
This project is licensed under the MIT License.
