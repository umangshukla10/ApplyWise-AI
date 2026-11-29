# APPLYWISE AI – DATABASE SCHEMA SPECIFICATION

This document details the relational database schema implemented in **ApplyWise AI**, supporting PostgreSQL (production) and H2 in-memory (testing and local validation).

---

## 1. Entity-Relationship Diagram (ERD)

```mermaid
erDiagram
    USERS ||--o{ JOB_APPLICATIONS : "owns"
    USERS ||--o{ RESUMES : "owns"
    USERS ||--o{ SAVED_QUESTIONS : "bookmarks"
    USERS ||--o{ INTERVIEWS : "schedules"
    JOB_APPLICATIONS ||--o{ SAVED_QUESTIONS : "context for"
    JOB_APPLICATIONS ||--o{ INTERVIEWS : "rounds for"

    USERS {
        bigint id PK
        varchar name
        varchar email UK
        varchar password
        timestamp created_at
        timestamp updated_at
    }

    JOB_APPLICATIONS {
        bigint id PK
        bigint user_id FK
        varchar company_name
        varchar job_role
        text job_description
        varchar location
        varchar job_type
        varchar salary_range
        date application_date
        date application_deadline
        varchar status
        varchar job_url
        text notes
        timestamp created_at
        timestamp updated_at
    }

    RESUMES {
        bigint id PK
        bigint user_id FK
        varchar file_name
        varchar stored_file_name
        varchar file_type
        bigint file_size
        varchar storage_path
        text extracted_text
        int word_count
        int version
        boolean is_active
        timestamp created_at
        timestamp updated_at
    }

    SAVED_QUESTIONS {
        bigint id PK
        bigint user_id FK
        bigint application_id FK
        text question
        varchar category
        varchar difficulty
        text expected_key_points
        text sample_answer
        text explanation
        text user_notes
        boolean is_bookmarked
        boolean is_mastered
        timestamp created_at
        timestamp updated_at
    }

    INTERVIEWS {
        bigint id PK
        bigint user_id FK
        bigint application_id FK
        varchar company_name
        varchar job_role
        varchar interview_type
        varchar status
        timestamp interview_date
        varchar location
        varchar interviewer_names
        text notes
        text feedback
        int rating
        timestamp created_at
        timestamp updated_at
    }
```

---

## 2. Table Specifications

### 2.1 `users` Table
Stores candidate authentication credentials and profile information.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Unique user identifier |
| `name` | `VARCHAR(255)` | `NOT NULL` | Candidate display name |
| `email` | `VARCHAR(255)` | `NOT NULL, UNIQUE` | Unique email / login username |
| `password` | `VARCHAR(255)` | `NOT NULL` | BCrypt encrypted password hash |
| `created_at` | `TIMESTAMP` | `NOT NULL, DEFAULT CURRENT_TIMESTAMP` | Account creation timestamp |
| `updated_at` | `TIMESTAMP` | `DEFAULT CURRENT_TIMESTAMP` | Last profile update timestamp |

---

### 2.2 `job_applications` Table
Tracks job application lifecycle and submission details.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Application primary key |
| `user_id` | `BIGINT` | `NOT NULL, FK -> users(id) ON DELETE CASCADE` | Owner candidate ID |
| `company_name` | `VARCHAR(150)` | `NOT NULL` | Company / Employer name |
| `job_role` | `VARCHAR(150)` | `NOT NULL` | Job title / position |
| `job_description`| `TEXT` | `NULL` | Full job description / requirements |
| `location` | `VARCHAR(100)` | `NULL` | Office city or remote status |
| `job_type` | `VARCHAR(30)` | `NULL` | Enum: `FULL_TIME`, `PART_TIME`, `CONTRACT`, `INTERNSHIP`, `REMOTE` |
| `salary_range` | `VARCHAR(100)` | `NULL` | Target or posted compensation |
| `application_date` | `DATE` | `NULL` | Date application was submitted |
| `application_deadline` | `DATE` | `NULL` | Listing expiration date |
| `status` | `VARCHAR(30)` | `NOT NULL, DEFAULT 'APPLIED'` | Enum: `APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`, `WITHDRAWN` |
| `job_url` | `VARCHAR(500)` | `NULL` | Application or posting hyperlink |
| `notes` | `TEXT` | `NULL` | Candidate private notes |
| `created_at` | `TIMESTAMP` | `NOT NULL, UPGRADE-SAFE` | Entity creation timestamp |
| `updated_at` | `TIMESTAMP` | `NULL` | Entity modification timestamp |

**Indexes**:
- `idx_applications_user_id` on `(user_id)`
- `idx_applications_status` on `(status)`
- `idx_applications_company` on `(company_name)`

---

### 2.3 `resumes` Table
Tracks candidate uploaded resumes, text extraction results, and version history.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Resume record identifier |
| `user_id` | `BIGINT` | `NOT NULL, FK -> users(id) ON DELETE CASCADE` | Owner candidate ID |
| `file_name` | `VARCHAR(255)` | `NOT NULL` | Original uploaded file name |
| `stored_file_name` | `VARCHAR(255)` | `NOT NULL, UNIQUE` | Secure UUID storage name |
| `file_type` | `VARCHAR(50)` | `NOT NULL` | MIME type (`application/pdf`) |
| `file_size` | `BIGINT` | `NOT NULL` | File size in bytes |
| `storage_path` | `VARCHAR(500)` | `NOT NULL` | Relative file path on server storage |
| `extracted_text` | `TEXT` | `NULL` | Apache PDFBox stripped plain text |
| `word_count` | `INT` | `NOT NULL, DEFAULT 0` | Extracted word count |
| `version` | `INT` | `NOT NULL` | Monotonically incrementing version |
| `is_active` | `BOOLEAN` | `NOT NULL, DEFAULT FALSE` | Flag for currently selected active resume |
| `created_at` | `TIMESTAMP` | `NOT NULL` | Upload timestamp |
| `updated_at` | `TIMESTAMP` | `NULL` | Last modified timestamp |

**Indexes**:
- `idx_resumes_user_id` on `(user_id)`
- `idx_resumes_active` on `(user_id, is_active)`

---

### 2.4 `saved_questions` Table
Stores interview prep questions, AI evaluation criteria, model answers, and candidate mastery state.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Saved question identifier |
| `user_id` | `BIGINT` | `NOT NULL, FK -> users(id) ON DELETE CASCADE` | Candidate ID |
| `application_id` | `BIGINT` | `NULL, FK -> job_applications(id) ON DELETE SET NULL` | Target role context |
| `question` | `TEXT` | `NOT NULL` | Interview prompt text |
| `category` | `VARCHAR(50)` | `NOT NULL` | Enum: `JAVA`, `SPRING_BOOT`, `SQL`, `SYSTEM_DESIGN`, `BEHAVIORAL`, `JOB_SPECIFIC` |
| `difficulty` | `VARCHAR(30)` | `NOT NULL` | Enum: `JUNIOR`, `MID`, `SENIOR` |
| `expected_key_points` | `TEXT` | `NULL` | Evaluation criteria (newline separated) |
| `sample_answer` | `TEXT` | `NULL` | Structured model answer |
| `explanation` | `TEXT` | `NULL` | Detailed conceptual explanation |
| `user_notes` | `TEXT` | `NULL` | Candidate personal study notes |
| `is_bookmarked` | `BOOLEAN` | `NOT NULL, DEFAULT TRUE` | Bookmark flag |
| `is_mastered` | `BOOLEAN` | `NOT NULL, DEFAULT FALSE` | Candidate mastery toggle |
| `created_at` | `TIMESTAMP` | `NOT NULL` | Record creation timestamp |
| `updated_at` | `TIMESTAMP` | `NULL` | Last update timestamp |

**Indexes**:
- `idx_saved_questions_user_id` on `(user_id)`
- `idx_saved_questions_cat` on `(category)`
- `idx_saved_questions_mastered` on `(is_mastered)`

---

### 2.5 `interviews` Table
Tracks scheduled interview rounds, meeting coordinates, and performance reflections.

| Column | Data Type | Constraints | Description |
|---|---|---|---|
| `id` | `BIGINT` | `PRIMARY KEY AUTO_INCREMENT` | Interview round identifier |
| `user_id` | `BIGINT` | `NOT NULL, FK -> users(id) ON DELETE CASCADE` | Candidate ID |
| `application_id` | `BIGINT` | `NULL, FK -> job_applications(id) ON DELETE SET NULL` | Linked application |
| `company_name` | `VARCHAR(150)` | `NOT NULL` | Employer company name |
| `job_role` | `VARCHAR(150)` | `NOT NULL` | Job role / title |
| `interview_type` | `VARCHAR(50)` | `NOT NULL, DEFAULT 'TECHNICAL'` | Enum: `TECHNICAL`, `BEHAVIORAL`, `HR_SCREENING`, `SYSTEM_DESIGN`, `ONLINE_ASSESSMENT`, `FINAL_ROUND` |
| `status` | `VARCHAR(30)` | `NOT NULL, DEFAULT 'SCHEDULED'` | Enum: `SCHEDULED`, `COMPLETED`, `RESCHEDULED`, `CANCELLED` |
| `interview_date` | `TIMESTAMP` | `NOT NULL` | Scheduled date and time |
| `location` | `VARCHAR(255)` | `NULL` | Meeting URL (Meet/Zoom) or office location |
| `interviewer_names` | `VARCHAR(255)` | `NULL` | Interviewer names / titles |
| `notes` | `TEXT` | `NULL` | Pre-interview preparation notes |
| `feedback` | `TEXT` | `NULL` | Post-interview reflections and questions asked |
| `rating` | `INT` | `NULL` | Candidate self-rating (1 to 5 stars) |
| `created_at` | `TIMESTAMP` | `NOT NULL` | Scheduling timestamp |
| `updated_at` | `TIMESTAMP` | `NULL` | Last update timestamp |

**Indexes**:
- `idx_interviews_user_id` on `(user_id)`
- `idx_interviews_date` on `(interview_date)`
- `idx_interviews_status` on `(status)`
