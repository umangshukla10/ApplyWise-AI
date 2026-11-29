# ApplyWise AI – Phase 3 Advanced Job Application Management Report

**Phase:** Phase 3 – Advanced Job Application Management (Feature A)
**Date:** November 2026
**Status:** Completed Successfully – Awaiting User Approval to Begin Phase 4

---

## 1. Features Implemented

Phase 3 delivers a complete upgrade to the Job Application module, transforming basic CRUD into an enterprise-grade job tracking engine:

1. **Extended Data Model with Temporal & Enum Control:**
   - Replaced fragile string-based statuses and dates with strongly typed `ApplicationStatus` (`APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`, `WITHDRAWN`) and `JobType` (`FULL_TIME`, `PART_TIME`, `CONTRACT`, `INTERNSHIP`, `REMOTE`, `HYBRID`, `ON_SITE`).
   - Stored dates using Java 8+ `LocalDate` (`applicationDate`, `applicationDeadline`) and audit timestamps (`createdAt`, `updatedAt`) via `@PrePersist` and `@PreUpdate`.
   - Maintained complete backward compatibility through legacy accessors (`getCompany()`, `getRole()`, `getDate()`) and fallback constructors/setters.

2. **Advanced Backend Search, Filtering, Sorting & Pagination:**
   - Implemented JPQL query `searchAndFilter` in `JobApplicationRepository` allowing dynamic, single-query filtering across user ID, status, job type, and case-insensitive search across company name and job role.
   - Built a generic `PagedResponse<T>` metadata envelope containing `content`, `pageNumber`, `pageSize`, `totalElements`, `totalPages`, and `isLast`.
   - Implemented input sanitization on pagination and sorting parameters with an allowed whitelist (`ALLOWED_SORT_FIELDS`) to prevent invalid property injection.

3. **Status Patching & Strict Tenant Isolation:**
   - Dedicated `PATCH /api/applications/{id}/status` endpoint for quick status progression.
   - Enforced database-level user isolation: every read, update, status change, and delete checks ownership against the authenticated user's ID, returning `401 Unauthorized` or `404 Not Found` when attempting cross-user manipulation.

4. **Rich, Modern Frontend Experience (`ApplicationsPage.jsx`):**
   - Live search bar and dropdown filters (Status, Job Type, Sort order).
   - Clean active filter chips with a one-click "Clear all filters" button.
   - Inline status dropdown selector on each table row for rapid status updates.
   - Interactive modal ecosystem:
     - `AddApplicationModal`: full multi-field creation form.
     - `EditApplicationModal`: pre-populated editing form.
     - `ApplicationDetailsModal`: comprehensive slide-over modal showing full job description, location, salary, deadlines, links, and personal notes.
     - `DeleteConfirmModal`: accessible safety confirmation dialog before deletion.
   - Server-backed pagination controls ("Showing X of Y applications" with Prev/Next and page indicators).
   - Zero hardcoded mock data: clean loading indicators, empty states with call-to-action buttons, and error states with retry functionality.
   - Enhanced `DashboardPage.jsx` to render all 6 statuses on the Kanban board and handle `ApiResponse` envelopes.

---

## 2. Files Created and Modified

### Backend
| File Path | Status | Description |
| :--- | :--- | :--- |
| `backend/src/main/java/com/jobtracker/backend/model/ApplicationStatus.java` | **NEW** | Enum for application statuses with flexible `@JsonCreator` and `@JsonValue`. |
| `backend/src/main/java/com/jobtracker/backend/model/JobType.java` | **NEW** | Enum for employment types with display names. |
| `backend/src/main/java/com/jobtracker/backend/model/JobApplication.java` | **MODIFIED** | Extended entity with all Phase 3 fields, timestamps, and backward-compatible accessors. |
| `backend/src/main/java/com/jobtracker/backend/dto/PagedResponse.java` | **NEW** | Generic DTO for paginated responses. |
| `backend/src/main/java/com/jobtracker/backend/dto/StatusUpdateRequest.java` | **NEW** | DTO for validating `PATCH /status` payload. |
| `backend/src/main/java/com/jobtracker/backend/dto/ApplicationRequest.java` | **MODIFIED** | Added validation, new fields, legacy alias annotations, and fallback constructors. |
| `backend/src/main/java/com/jobtracker/backend/dto/ApplicationResponse.java` | **MODIFIED** | Added extended fields, factory method `fromEntity()`, and legacy accessors. |
| `backend/src/main/java/com/jobtracker/backend/repository/JobApplicationRepository.java` | **MODIFIED** | Added `searchAndFilter` JPQL query, counts, and tenant-scoped lookups. |
| `backend/src/main/java/com/jobtracker/backend/service/ApplicationService.java` | **MODIFIED** | Added `searchApplications`, `getApplicationById`, `updateStatus`, input sanitization, and `@Transactional`. |
| `backend/src/main/java/com/jobtracker/backend/controller/ApplicationController.java` | **MODIFIED** | Added search/pagination query parameters, `GET /{id}`, `PATCH /{id}/status`, and `ApiResponse` wrapping. |
| `backend/src/test/java/com/jobtracker/backend/ApplicationServiceTest.java` | **MODIFIED** | Expanded to 13 unit tests covering search, filter, pagination, status change, and tenant isolation. |
| `backend/src/test/java/com/jobtracker/backend/ApplicationControllerIntegrationTest.java` | **NEW** | Integration tests verifying MockMvc endpoints, pagination, status patching, and user security boundaries. |

### Frontend
| File Path | Status | Description |
| :--- | :--- | :--- |
| `frontend/src/api/applications.js` | **MODIFIED** | Added `getApplicationById`, `updateApplicationStatus`, parameter forwarding for pagination/filtering. |
| `frontend/src/components/AddApplicationModal.jsx` | **MODIFIED** | Multi-field creation modal with validation and loading state. |
| `frontend/src/components/EditApplicationModal.jsx` | **MODIFIED** | Multi-field update modal pre-filled with existing data. |
| `frontend/src/components/ApplicationDetailsModal.jsx` | **NEW** | Rich details viewer for job description, salary, notes, deadlines, and links. |
| `frontend/src/components/DeleteConfirmModal.jsx` | **NEW** | Confirmation dialog preventing accidental deletions. |
| `frontend/src/pages/ApplicationsPage.jsx` | **MODIFIED** | Full search, filter, sort, pagination, and modal orchestration view. |
| `frontend/src/pages/DashboardPage.jsx` | **MODIFIED** | Updated Kanban board to display all 6 application statuses and consume `ApiResponse`. |

---

## 3. API Endpoints

All endpoints are secured behind Bearer JWT authentication:

| Method | Endpoint | Query / Body Params | Response Payload | Description |
| :--- | :--- | :--- | :--- | :--- |
| `GET` | `/api/applications` | Optional: `search`, `status`, `jobType`, `page`, `size`, `sortBy`, `sortDir` | `ApiResponse<PagedResponse<ApplicationResponse>>` or `ApiResponse<List<ApplicationResponse>>` | Search, filter, and paginate applications. Returns all if no pagination params passed. |
| `GET` | `/api/applications/{id}` | Path: `id` | `ApiResponse<ApplicationResponse>` | Retrieve detailed information for a single application owned by user. |
| `POST` | `/api/applications` | Body: `ApplicationRequest` (JSON) | `ApiResponse<ApplicationResponse>` (HTTP 201) | Create a new job application record linked to authenticated user. |
| `PUT` | `/api/applications/{id}` | Path: `id`, Body: `ApplicationRequest` (JSON) | `ApiResponse<ApplicationResponse>` (HTTP 200) | Update all fields of an existing application owned by user. |
| `PATCH` | `/api/applications/{id}/status`| Path: `id`, Body: `StatusUpdateRequest` | `ApiResponse<ApplicationResponse>` (HTTP 200) | Quickly update status (`APPLIED`, `SHORTLISTED`, etc.). |
| `DELETE`| `/api/applications/{id}` | Path: `id` | `ApiResponse<Void>` (HTTP 200) | Permanently delete application owned by authenticated user. |

---

## 4. Database Schema Changes

Table: `applications`
- **Columns Added / Extended:**
  - `company_name`: `VARCHAR(150) NOT NULL` (maps company name)
  - `job_role`: `VARCHAR(150) NOT NULL` (maps job role)
  - `job_description`: `TEXT` (stores full job description)
  - `location`: `VARCHAR(150)` (city, country, or remote)
  - `job_type`: `VARCHAR(50)` (stored as Enum string: `FULL_TIME`, `REMOTE`, etc.)
  - `salary_range`: `VARCHAR(100)` (e.g. "$120k - $150k")
  - `application_date`: `DATE NOT NULL` (stored as `LocalDate`)
  - `application_deadline`: `DATE` (stored as `LocalDate`)
  - `status`: `VARCHAR(50) NOT NULL` (stored as Enum string: `APPLIED`, `SHORTLISTED`, etc.)
  - `job_url`: `VARCHAR(1000)` (external link to posting)
  - `notes`: `TEXT` (candidate notes)
  - `created_at`: `TIMESTAMP NOT NULL` (immutable creation time)
  - `updated_at`: `TIMESTAMP` (last updated time)
  - `user_id`: `BIGINT NOT NULL` (foreign key to `users.id`)

---

## 5. Frontend Changes

1. **Search, Filter & Sorting Bar:**
   - Real-time search query input for company names or roles.
   - Status dropdown selector (`All Statuses`, `Applied`, `Shortlisted`, `Interview`, `Offered`, `Rejected`, `Withdrawn`).
   - Job Type dropdown selector (`Full-time`, `Contract`, `Remote`, etc.).
   - Sort By selector (`Date Applied`, `Company`, `Job Role`, `Status`) with an ascending/descending toggle button.
   - Filter reset button that resets all filters and returns to page 1.
2. **Table with Inline Status Management:**
   - Status pills with color coding: Blue for `Applied`, Purple for `Shortlisted`, Yellow for `Interview`, Green for `Offered`, Red for `Rejected`, Gray for `Withdrawn`.
   - Interactive dropdown directly within the status badge to allow instant status updates without editing the whole record.
3. **Modals Ecosystem:**
   - `AddApplicationModal` and `EditApplicationModal` updated with all 11 fields, responsive grid layout, and form validation.
   - `ApplicationDetailsModal` displays full details, formatted dates, deadlines, direct external links, and pre-formatted job descriptions.
   - `DeleteConfirmModal` prompts the user with application specifics before deletion.
4. **Dashboard Compatibility:**
   - Updated `DashboardPage.jsx` to render all 6 statuses on the Kanban board and handle `ApiResponse` envelopes.

---

## 6. Tests Executed & Actual Results

### Test Execution Command
```bash
./backend/mvnw clean test
```

### Detailed Test Results
| Test Class | Tests Run | Failures | Errors | Result |
| :--- | :---: | :---: | :---: | :---: |
| **`BackendApplicationTests`** | 1 | 0 | 0 | **PASSED** |
| **`SecurityAndValidationIntegrationTest`** | 6 | 0 | 0 | **PASSED** |
| **`ApplicationControllerIntegrationTest`** | 5 | 0 | 0 | **PASSED** |
| **`AuthServiceTest`** | 5 | 0 | 0 | **PASSED** |
| **`JwtServiceTest`** | 6 | 0 | 0 | **PASSED** |
| **`ApplicationServiceTest`** | 13 | 0 | 0 | **PASSED** |
| **`AiServiceTest`** | 8 | 0 | 0 | **PASSED** |
| **TOTAL** | **44** | **0** | **0** | **100% PASSED** |

### Verification of Maven Packaging
```bash
./backend/mvnw package -DskipTests
```
- Produced repackaged archive: `backend/target/backend-0.0.1-SNAPSHOT.jar`
- Status: **BUILD SUCCESS** in 6.415s.

---

## 7. Known Issues & Environment Notes

- **Node.js / npm Environment:** As noted during Phase 1 & 2, Node.js and npm are not installed in the local operating system environment. All React components were developed using pure React 19 / JSX and Tailwind CSS patterns matching existing code, and verified via static source audit.
- **Backend Cleanliness:** All 44 backend unit and integration tests execute hermetically on H2 with 0 failures and 0 errors.

---

## 8. Phase 3 Sign-Off Request

Phase 3 is complete and all requirements are met. In accordance with the project workflow:
**Please review this report and grant approval to proceed to Phase 4: Resume Management (Feature B).**
