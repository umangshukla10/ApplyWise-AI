# APPLYWISE AI – SYSTEM ARCHITECTURE

## 1. Architectural Overview

**ApplyWise AI – Smart Job Application & Career Assistant** is built as a production-grade, enterprise-ready full-stack platform following the **Controller-Service-Repository** pattern. It integrates deterministic algorithmic intelligence with generative large language models (Google Gemini) while maintaining rock-solid fault tolerance, zero-failure fallbacks, and multi-tenant isolation.

```mermaid
graph TD
    Client["React 19 SPA (Vite, Tailwind, Axios)"]
    Gateway["Spring Security & JwtAuthFilter"]
    Controllers["REST Controllers (/api/*)"]
    Services["Business Services Layer"]
    AI["Dual-Engine AI Layer (SkillMatchingService & Gemini REST Client)"]
    PDF["Apache PDFBox 3.0.4 Text Extraction Engine"]
    Repositories["Spring Data JPA Repositories"]
    DB[("PostgreSQL (Prod) / H2 (Test)")]
    Disk[("Secure Local Storage uploads/resumes")]

    Client -->|Bearer JWT HTTP Requests| Gateway
    Gateway -->|Validated SecurityContext| Controllers
    Controllers --> Services
    Services --> AI
    Services --> PDF
    Services --> Repositories
    Services --> Disk
    Repositories --> DB
```

---

## 2. Core Architectural Pillars

### 2.1 Security & Multi-Tenant Isolation
- **Stateless Authentication**: Uses `jjwt 0.11.5` with cryptographically secure HS256 keys (minimum 256-bit entropy).
- **Graceful JWT Error Handling**: `JwtAuthFilter` intercepts expired, malformed, or untrusted tokens before reaching DispatcherServlet and writes clean, standardized `ApiResponse<Void>` JSON payloads with HTTP 401 status.
- **Tenant Isolation**: Every JPA entity (`JobApplication`, `Resume`, `SavedQuestion`, `Interview`) has a direct `@ManyToOne` association with `User`. Services resolve the authenticated user from `SecurityContextHolder` and enforce ownership checks on every read, write, update, and delete operation.
- **Hermetic Test Profile**: Integration tests activate the `@ActiveProfiles("test")` profile using an in-memory H2 database, ensuring zero dependencies on external database instances.

---

### 2.2 Dual-Engine AI Architecture

```mermaid
flowchart LR
    A["Job Description & Resume Text"] --> B{"Gemini API Key Available?"}
    B -->|Yes| C["Call Gemini 2.5 Flash"]
    B -->|No / Rate-Limit / Timeout| D["Deterministic Java Keyword Engine"]
    C -->|Success| E["Combine Scores: 40% Algorithmic + 60% Semantic"]
    C -->|Failure / HTTP 429| D
    D --> F["Pure Algorithmic Match Result (aiAssisted: false)"]
    E --> G["Hybrid Result (aiAssisted: true)"]
```

1. **Pure Java Algorithmic Engine (`SkillMatchingService`)**:
   - 60+ technical skill definitions mapped to canonical names.
   - Word-boundary regex matching with synonym normalization (`k8s` -> `Kubernetes`, `postgres` -> `PostgreSQL`, `reactjs` -> `React`).
   - Categorized skills: Languages, Frameworks, Cloud, Databases, DevOps, Tools.
2. **Generative Semantic Engine (`AiService`)**:
   - Uses Spring `RestClient` with configured connect and read timeouts (12 seconds).
   - Strict system instructions preventing hallucinations or inflating candidate scores.
   - Structured JSON response parsing.
   - Resilient circuit breaking: on rate-limits (HTTP 429), timeouts, or missing keys, automatically drops down to pure Java algorithmic evaluation without failing candidate requests.

---

### 2.3 Resume Processing Pipeline

1. **Multi-Tier File Validation**:
   - MIME type verification (`application/pdf`).
   - Extension whitelist (`.pdf`).
   - Size limitation (maximum 10 MB).
   - **Magic Bytes Validation**: Inspects the first 5 binary bytes to ensure they strictly equal `%PDF-` (`0x25 0x50 0x44 0x2D 0x2D`).
2. **Secure Disk Storage**:
   - Stores files in `uploads/resumes/{userId}/<UUID>.pdf` outside public web roots.
   - Prevents path traversal vulnerabilities (`..`).
3. **Text Stripping**:
   - Apache PDFBox 3.0.4 (`Loader.loadPDF` and `PDFTextStripper`).
   - Extracts plain text and computes clean word count during upload.
4. **Lifecycle & Versioning**:
   - Monotonically increasing version counter per candidate.
   - Atomic active resume toggle (`@Modifying` deactivation of existing active resumes prior to activating new).
   - Safe file deletion from physical disk upon database row deletion.

---

### 2.4 Interview Management & Automated Pipeline Sync

- **Smart Pipeline Synchronization**: When scheduling an interview round linked to an application in `APPLIED` or `SHORTLISTED` status, `InterviewService` automatically advances the application's status to `INTERVIEW`.
- **Preparation & Reflection Loop**:
  - Pre-interview preparation notes.
  - One-click jump to `InterviewPrepPage` with pre-filled application context.
  - Post-interview reflections with 1-to-5 star rating and question log.

---

### 2.5 Advanced Analytics Engine (`DashboardService`)

- Non-blocking JPA count and pagination aggregation.
- Real-time conversion calculations:
  - Interview Rate: `(Interview + Offered) / Total * 100`
  - Offer Rate: `Offered / Total * 100`
- Zero-division guard: defaults cleanly to 0% when applications count is zero.
- Live preview of top 5 upcoming interview rounds and 5 recent applications.
