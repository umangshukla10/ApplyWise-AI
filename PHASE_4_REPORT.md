# ApplyWise AI – Phase 4: Resume Management (Feature B) Report

## 1. Executive Summary

| Phase | Status | Test Coverage | Changes Implemented |
|---|---|---|---|
| **Phase 4: Resume Management (Feature B)** | **COMPLETED & VERIFIED** | **64 / 64 Tests Passing (100%)** | Apache PDFBox 3.0.4, Resume entity & repository, multi-tier validation (MIME, size, extension, magic bytes), text extraction, safe disk storage outside web root, version control & activation, REST endpoints, React ResumesPage with drag-and-drop & text inspector. |

In Phase 4, we designed and built the complete **Resume Management (Feature B)** module for **ApplyWise AI – Smart Job Application & Career Assistant**. This enables users to upload PDF resumes, extracts text content reliably using Apache PDFBox 3.0.4, safely persists files with UUID naming outside public directories, provides seamless version control with atomic active resume selection, and delivers an intuitive, modern React interface.

---

## 2. Architectural Decisions & Security Highlights

### A. Apache PDFBox 3.0.4 Modern Engine
- **Why PDFBox 3.0.4?** Apache PDFBox is the industry standard Java library for reading and manipulating PDF documents. In version 3.0.4, PDFBox modernized its API from `PDDocument.load` to `Loader.loadPDF(byte[])`, offering improved thread safety, reduced memory footprint, and native support for Java 21 LTS.
- **Text Extraction:** Implemented using `PDFTextStripper` with `stripper.setSortByPosition(true)` to ensure that text lines and columns are extracted in logical reading order rather than raw PDF drawing instruction order.
- **Control Character Filtering:** Extracted raw strings are sanitized of non-printable ASCII control characters (`[\x00-\x08\x0B\x0C\x0E-\x1F]`) while preserving standard line breaks and tabs.

### B. Multi-Tier Secure File Validation
To prevent security threats such as malicious executable uploads, script injection, and path traversal:
1. **Empty File Check:** Rejects empty or null uploads.
2. **File Size Check:** Enforces 10 MB max limit on both frontend and backend (`app.storage.max-file-size` & `spring.servlet.multipart.max-file-size`).
3. **MIME Type Validation:** Ensures `file.getContentType()` is `application/pdf` or `application/x-pdf`.
4. **Extension Validation:** Verifies file ends with `.pdf` (case-insensitive).
5. **Magic Bytes Verification:** Inspects the first 5 bytes of the file stream against `%PDF-` (`0x25, 0x50, 0x44, 0x46, 0x2D`). Files disguised with a `.pdf` extension (e.g. renamed `.sh` or `.exe` files) are rejected with HTTP 400 Bad Request before parsing.
6. **Path Traversal Protection:** Strips directory sequences (`..`, `/`, `\`) from original filenames using `StringUtils.cleanPath()` and validates that the resolved storage path remains strictly inside the user's isolated storage root.

### C. Secure Disk Storage Strategy
- Uploaded files are **never placed inside public web directories** (`public/`, `static/`, or `dist/`).
- Stored under a configurable root directory `${app.storage.upload-dir:uploads/resumes}`.
- Resumes are segregated per user: `uploads/resumes/{userId}/`.
- Stored filenames use randomized UUIDs (`<uuid>.pdf`), separating the physical disk name from the user's original display name (`fileName`).
- Uploaded files are stored strictly as static assets with no execution rights.

### D. Version Lifecycle & Atomic Activation
- Each user maintains an independent version sequence: `version = max(version) + 1`.
- Exactly one resume per user is designated as `isActive = true`.
- On upload, if `setActive=true` (or if it is the user's first resume), all existing resumes for that user are deactivated atomically via `@Modifying` JPQL, and the new resume is marked active.
- If an active resume is deleted, `ResumeService` automatically promotes the newest remaining version for that user to active status.

---

## 3. Database Schema: `resumes` Table

```sql
CREATE TABLE resumes (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    file_name VARCHAR(255) NOT NULL,
    stored_file_name VARCHAR(255) NOT NULL,
    file_type VARCHAR(50) NOT NULL,
    file_size BIGINT NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    extracted_text TEXT,
    word_count INTEGER NOT NULL DEFAULT 0,
    version INTEGER NOT NULL,
    is_active BOOLEAN NOT NULL DEFAULT false,
    created_at TIMESTAMP NOT NULL,
    updated_at TIMESTAMP NOT NULL
);

CREATE INDEX idx_resumes_user_version ON resumes(user_id, version DESC);
CREATE INDEX idx_resumes_user_active ON resumes(user_id, is_active);
```

---

## 4. REST API Endpoints

All endpoints require JWT authentication (`Authorization: Bearer <token>`) and enforce user tenant isolation.

| Method | Endpoint | Description | Status Code |
|---|---|---|---|
| `POST` | `/api/resumes/upload` | Upload PDF (multipart/form-data: `file`, optional `setActive` bool) | `201 Created` |
| `GET` | `/api/resumes` | List all resume versions for current user (newest first) | `200 OK` |
| `GET` | `/api/resumes/active` | Get current active resume for user | `200 OK` (or 404) |
| `GET` | `/api/resumes/{id}` | Get specific resume details including full extracted text | `200 OK` |
| `PATCH` | `/api/resumes/{id}/activate` | Switch active version to this resume | `200 OK` |
| `GET` | `/api/resumes/{id}/download` | Stream original PDF file with Content-Disposition | `200 OK` |
| `DELETE` | `/api/resumes/{id}` | Delete resume record and remove disk file | `200 OK` |

---

## 5. Frontend Implementation

### A. ResumesPage (`frontend/src/pages/ResumesPage.jsx`)
- **Drag-and-Drop Zone:** Intuitive file upload area with live visual drop feedback, file type checking, size check (< 10 MB), and optional "Set as active immediately" toggle.
- **Active Resume Highlight Banner:** Card highlighting the user's active version, file size, word count, upload date, and quick action buttons ("View Extracted Text", "Download PDF").
- **Version History Table:** Displays all uploaded versions with version tags (`v1`, `v2`, etc.), status badges (Active vs Inactive), file sizes, upload timestamps, and inline action buttons.
- **Extracted Text Inspector Modal:** Scrollable modal allowing users to inspect the parsed text from Apache PDFBox, perform keyword searches within the text, and copy text to clipboard with 1-click.
- **Delete Confirmation Modal:** Safe deletion dialog explaining that the file and extracted text will be permanently deleted, and showing auto-promotion warning if deleting an active version.

### B. Navbar (`frontend/src/components/Navbar.jsx`)
- Upgraded logo and branding to **ApplyWise AI** with `AW` badge.
- Added **Resumes** navigation link alongside Dashboard, Applications, and AI Advisor.

### C. App Routing (`frontend/src/App.jsx`)
- Registered protected route `/resumes` requiring authentication via `<ProtectedRoute>`.

---

## 6. Verification and Test Results

Executed complete clean backend test suite with `./mvnw clean test`:

```text
[INFO] Running com.jobtracker.backend.BackendApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.SecurityAndValidationIntegrationTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ResumeControllerIntegrationTest
[INFO] Tests run: 9, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ApplicationControllerIntegrationTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.AuthServiceTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.JwtServiceTest
[INFO] Tests run: 6, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ApplicationServiceTest
[INFO] Tests run: 13, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.ResumeServiceTest
[INFO] Tests run: 11, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.jobtracker.backend.AiServiceTest
[INFO] Tests run: 8, Failures: 0, Errors: 0, Skipped: 0
[INFO]
[INFO] Results:
[INFO] Tests run: 64, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

---

## 7. Files Created and Modified

### Created Files:
1. `backend/src/main/java/com/jobtracker/backend/model/Resume.java`
2. `backend/src/main/java/com/jobtracker/backend/repository/ResumeRepository.java`
3. `backend/src/main/java/com/jobtracker/backend/dto/ResumeResponse.java`
4. `backend/src/main/java/com/jobtracker/backend/service/ResumeService.java`
5. `backend/src/main/java/com/jobtracker/backend/controller/ResumeController.java`
6. `backend/src/test/java/com/jobtracker/backend/ResumeServiceTest.java`
7. `backend/src/test/java/com/jobtracker/backend/ResumeControllerIntegrationTest.java`
8. `frontend/src/api/resumes.js`
9. `frontend/src/pages/ResumesPage.jsx`
10. `PHASE_4_REPORT.md`

### Modified Files:
1. `backend/pom.xml` – Added `org.apache.pdfbox:pdfbox:3.0.4`.
2. `backend/src/main/resources/application.yml` – Added multipart upload limits and `app.storage` config.
3. `backend/src/test/resources/application-test.yml` – Added test storage directory config.
4. `backend/src/test/java/com/jobtracker/backend/ApplicationControllerIntegrationTest.java` – Added Resume cleanup to prevent foreign key constraint violations across test suites.
5. `frontend/src/components/Navbar.jsx` – Added Resumes navigation link and updated ApplyWise AI branding.
6. `frontend/src/App.jsx` – Registered `/resumes` protected route.
7. `.env.example` – Added `UPLOAD_DIR` documentation.
8. `.gitignore` – Added `uploads/` and `backend/uploads/` to prevent committing files.

---

## 8. Next Step: Phase 5 – AI Resume Matcher (Feature C)

Upon approval, Phase 5 will implement the **AI Resume Matcher**:
- Dual-engine matching:
  - Algorithmic Java skill extraction and score calculation (`SkillMatchingService`).
  - Google Gemini semantic matching for nuance, strengths, missing skills, and actionable improvement suggestions.
- Comparison between the user's active resume and any target job application description.
- Transparent score calculations with detailed match breakdowns.
