# 🛡️ ApplyWise AI – Production Readiness Audit & Hardening Report

**System:** ApplyWise AI – Smart Job Application & Career Assistant
**Auditor / Architect:** Senior Java Spring Boot & React Full-Stack Engineer
**Date:** November 2026
**Status:** ✅ **PRODUCTION READY – AUDIT COMPLETE & HARDENED**

---

## 1. Executive Summary

A comprehensive production readiness audit was performed on the **ApplyWise AI** full-stack repository (`job-tracker-dev`). All hardcoded secrets, misconfigurations, architecture inconsistencies, Docker anomalies, and documentation discrepancies have been resolved.

The backend is built on **Java 21** and **Spring Boot 3.5.0**, backed by **PostgreSQL** and an in-memory **H2** hermetic test profile. The automated test suite features **16 test classes and 114 tests with 100% pass rate** (0 failures, 0 errors, 0 skipped). A fresh, production-grade executable JAR (`backend-0.0.1-SNAPSHOT.jar`) has been compiled and verified.

---

## 2. Audit Resolution Matrix (All 10 Objectives)

| # | Objective | Finding Before Audit | Action Taken & Hardening Fix | Status |
|---|---|---|---|:---:|
| **1** | **Remove hardcoded DB credentials & JWT secrets** | `application.yml` contained default fallback password `postgres` and a static dev JWT secret. | Removed all fallback passwords and secrets from `application.yml`. Production strictly requires `${DB_PASSWORD}` and `${JWT_SECRET}`. Created separate `application-dev.yml` for local developer convenience. | ✅ Resolved |
| **2** | **Require secure environment configuration** | Single `application.yml` conflated local development defaults with production requirements. | Split profiles into `application.yml` (production-enforced) and `application-dev.yml` (dev defaults). Updated `.env.example` with cryptographically secure placeholders and instructions (`openssl rand -base64 32`). | ✅ Resolved |
| **3** | **Ensure JWT config fails safely** | `JwtService.getSigningKey()` had no explicit guard if secret was uninitialized or blank. | Added defensive state validation in `getSigningKey()` throwing `IllegalStateException("JWT signing key has not been initialized...")`. Added unit test `testGetSigningKeyUninitialized()`. | ✅ Resolved |
| **4** | **Resolve inconsistent PDF upload limits** | Code and documentation mixed 5 MB and 10 MB limits across backend, frontend, and markdown specs. | Standardized on **10 MB** (`10485760` bytes) across Spring Boot multipart config, `ResumeService`, unit tests (`ResumeServiceTest`), React UI (`ResumesPage.jsx`), Nginx reverse proxy (`client_max_body_size 10M`), and documentation. | ✅ Resolved |
| **5** | **Correct README test counts with Surefire reports** | `README.MD` had inaccurate or generic test counts. | Replaced counts with exact breakdown from Maven Surefire reports: **16 test classes, 114 tests, 0 failures, 0 errors**. | ✅ Resolved |
| **6** | **Replace absolute local file links** | Multiple documentation files contained absolute local paths (`file:///Users/mac/...`). | Replaced all absolute links with relative Markdown links (`./ARCHITECTURE.md`, `./DATABASE_SCHEMA.md`, etc.). Zero `file:///` links remain in the workspace. | ✅ Resolved |
| **7** | **Configure React production API URL** | `axios.js` fell back to `"http://localhost:8080"` if `VITE_API_BASE_URL` was unset in production builds. | Updated `axios.js` to inspect `import.meta.env.DEV`: in production, unset env var defaults to `""` (same-origin relative URL for Nginx proxying). Created `frontend/.env.example` and `frontend/.env.production`. | ✅ Resolved |
| **8** | **Review Docker Compose and Dockerfiles** | Backend Dockerfile was misplaced inside Java source directory (`com/jobtracker/backend/Dockerfile`). Frontend had no Dockerfile. Compose lacked persistent volumes and healthchecks. | Relocated backend Dockerfile to `backend/Dockerfile` with upload dir creation. Created multi-stage `frontend/Dockerfile` and `frontend/nginx.conf` (SPA routing + `/api/` reverse proxy). Updated `docker-compose.yml` with healthchecks, restart policies, and named volumes (`postgres_data`, `resume_uploads`). Created `.dockerignore` files. | ✅ Resolved |
| **9** | **Add missing walkthrough.md** | Root repository lacked a consolidated `walkthrough.md`. | Created `./walkthrough.md` in repository root detailing Phases 1 through 9 with component diagrams, architecture summaries, and verification steps. | ✅ Resolved |
| **10** | **Rebuild executable JAR & run test suite** | Need clean test execution and fresh build artifact. | Ran `./mvnw clean test`: **114 passing tests, 0 failures**. Built fresh executable JAR `backend/target/backend-0.0.1-SNAPSHOT.jar` via `./mvnw package -DskipTests`. | ✅ Resolved |

---

## 3. Test Verification & Surefire Metrics

All tests execute hermetically using Spring Boot's test profile (`@ActiveProfiles("test")`) backed by an in-memory H2 database.

### Detailed Surefire Test Execution Breakdown:
```
[INFO] Results:
[INFO]
[INFO] Tests run: 114, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

| Test Class | Tests | Failures | Errors | Focus Area |
|---|:---:|:---:|:---:|---|
| `BackendApplicationTests` | 1 | 0 | 0 | Spring Boot application context load |
| `AuthServiceTest` | 5 | 0 | 0 | Registration, login, password hashing, duplicate email detection |
| `JwtServiceTest` | 7 | 0 | 0 | Token generation, claims extraction, expiration, uninitialized key guard |
| `ApplicationServiceTest` | 13 | 0 | 0 | Job application CRUD, search, status filtering, pagination, tenant isolation |
| `ApplicationControllerIntegrationTest` | 5 | 0 | 0 | MockMvc security and JSON contracts for `/api/applications` |
| `SecurityAndValidationIntegrationTest` | 6 | 0 | 0 | Unauthenticated 401 handling, expired token rejection, input validation |
| `ResumeServiceTest` | 11 | 0 | 0 | Magic bytes validation, 10MB limit enforcement, text extraction, versioning |
| `ResumeControllerIntegrationTest` | 9 | 0 | 0 | MockMvc PDF upload, download stream, activation, deletion |
| `SkillMatchingServiceTest` | 5 | 0 | 0 | Deterministic keyword matching, synonym normalization, skill extraction |
| `AiServiceTest` | 12 | 0 | 0 | Scoring algorithms, Gemini LLM client, circuit breaker fallbacks |
| `AiControllerIntegrationTest` | 4 | 0 | 0 | MockMvc AI match endpoint and resume improvement recommendations |
| `InterviewPrepServiceTest` | 10 | 0 | 0 | AI interview questions, question bank fallback, bookmarking, study metrics |
| `InterviewPrepControllerIntegrationTest` | 8 | 0 | 0 | MockMvc interview prep endpoints and category queries |
| `InterviewServiceTest` | 9 | 0 | 0 | Multi-round scheduling, round types, status auto-synchronization |
| `InterviewControllerIntegrationTest` | 7 | 0 | 0 | MockMvc interview scheduling, updates, and feedback |
| `DashboardControllerIntegrationTest` | 2 | 0 | 0 | Candidate dashboard metrics, conversion math, multi-tenant verification |
| **Total** | **114** | **0** | **0** | **100% Pass Rate** |

---

## 4. Production Deployment Guide

### Option A: Complete Docker Compose Deployment (Recommended)

1. **Clone the repository and copy the environment template:**
   ```bash
   cp .env.example .env
   ```

2. **Configure production secrets in `.env`:**
   ```bash
   # Set active profile to prod
   SPRING_PROFILES_ACTIVE=prod

   # Database settings
   POSTGRES_DB=jobtracker
   POSTGRES_USER=postgres
   POSTGRES_PASSWORD=generate_a_secure_postgres_password_here

   # Generate a 256-bit cryptographically secure JWT secret
   JWT_SECRET=$(openssl rand -base64 32)

   # Google Gemini AI API Key (Optional)
   GEMINI_API_KEY=your_actual_gemini_api_key
   ```

3. **Build and launch all services:**
   ```bash
   docker compose up -d --build
   ```

4. **Verify running containers:**
   ```bash
   docker compose ps
   ```
   - `applywise-postgres`: PostgreSQL 15 database with persistent volume `postgres_data`.
   - `applywise-backend`: Spring Boot 3.5.0 REST API connected to PostgreSQL, volume `resume_uploads` on `/app/uploads/resumes`.
   - `applywise-frontend`: Nginx serving the compiled React bundle on port 5173 (or 80) and reverse-proxying `/api/` requests to `http://backend:8080/api/`.

---

### Option B: Standalone Spring Boot JAR & External PostgreSQL

1. **Provision a PostgreSQL database:**
   ```sql
   CREATE DATABASE jobtracker;
   ```

2. **Set environment variables:**
   ```bash
   export SPRING_PROFILES_ACTIVE=prod
   export DB_URL=jdbc:postgresql://your-db-host:5432/jobtracker
   export DB_USERNAME=your_db_user
   export DB_PASSWORD=your_secure_db_password
   export JWT_SECRET=$(openssl rand -base64 32)
   export GEMINI_API_KEY=your_gemini_key_if_available
   export CORS_ALLOWED_ORIGINS=https://applywise.yourdomain.com
   export UPLOAD_DIR=/var/data/applywise/resumes
   ```

3. **Run the pre-built executable JAR:**
   ```bash
   java -jar backend/target/backend-0.0.1-SNAPSHOT.jar
   ```

4. **Build and serve the React Frontend:**
   ```bash
   cd frontend
   npm ci
   npm run build
   # Serve 'dist' directory via Nginx, Apache, or Cloudflare Pages
   ```

---

## 5. Outstanding Production Risks & Recommended Enhancements

While ApplyWise AI is fully stabilized and hardened for deployment, the following operational enhancements are recommended for enterprise-scale traffic:

1. **TLS / HTTPS Termination:**
   - In production environments, place an SSL/TLS terminator (e.g., Cloudflare, AWS ALB, Traefik, or Let's Encrypt Certbot) in front of the application to ensure all JWT tokens and resumes in transit are encrypted over HTTPS.
2. **Object Storage Migration (Amazon S3 / Google Cloud Storage / Azure Blob):**
   - The current implementation stores resumes on local disk (`UPLOAD_DIR`). While persistent Docker volumes prevent data loss, horizontal scaling across multiple container instances requires migrating `ResumeService` to store files in S3 or MinIO.
3. **API Rate Limiting & DoS Protection:**
   - Although Gemini calls are protected by timeouts and circuit breakers, unauthenticated endpoints (`/api/auth/**`) and AI analysis endpoints (`/api/ai/**`) should be protected by IP-based rate limiting (e.g., Bucket4j or Nginx `limit_req_zone`).
4. **JWT Revocation / Refresh Token Flow:**
   - Current JWT tokens expire after 24 hours. For advanced security compliance, implement short-lived access tokens (15 minutes) paired with HTTP-only cookie refresh tokens stored in Redis for instantaneous revocation upon user logout.
5. **Observability & APM:**
   - Add Spring Boot Actuator with Micrometer and Prometheus endpoints (`/actuator/prometheus`) to monitor JVM memory, GC pauses, and endpoint response percentiles under load.

---

## 6. Audit Sign-off

- [x] All 10 master objectives verified and completed.
- [x] No hardcoded passwords or secrets in version-controlled files.
- [x] 114/114 automated tests passing in Maven.
- [x] Production JAR built successfully.
- [x] Relative documentation links established.
- [x] Production Docker containerization configured and validated.
