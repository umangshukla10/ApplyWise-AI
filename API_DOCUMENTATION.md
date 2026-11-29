# APPLYWISE AI – REST API SPECIFICATION

This catalog documents the complete REST API for **ApplyWise AI – Smart Job Application & Career Assistant**.

All protected endpoints require an `Authorization: Bearer <JWT_TOKEN>` HTTP header.
All responses adhere to the standard `ApiResponse<T>` envelope format:

```json
{
  "success": true,
  "message": "Operation completed successfully",
  "data": { ... },
  "status": 200,
  "timestamp": "2026-11-27T01:00:00"
}
```

---

## 1. Authentication Endpoints (`/api/auth`)

### 1.1 Register User
- **Method**: `POST`
- **Path**: `/api/auth/register`
- **Auth**: Public
- **Request Body**:
  ```json
  {
    "name": "Alice Morgan",
    "email": "alice@applywise.ai",
    "password": "StrongPassword123!"
  }
  ```
- **Response**: `200 OK`
  ```json
  {
    "success": true,
    "message": "User registered successfully",
    "data": {
      "token": "eyJhbGciOiJIUzI1NiJ9...",
      "name": "Alice Morgan",
      "email": "alice@applywise.ai"
    }
  }
  ```

### 1.2 Login User
- **Method**: `POST`
- **Path**: `/api/auth/login`
- **Auth**: Public
- **Request Body**:
  ```json
  {
    "email": "alice@applywise.ai",
    "password": "StrongPassword123!"
  }
  ```
- **Response**: `200 OK` (returns JWT token and profile info)

---

## 2. Job Application Endpoints (`/api/applications`)

### 2.1 Create Application
- **Method**: `POST`
- **Path**: `/api/applications`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "companyName": "Google",
    "jobRole": "Senior Java Backend Engineer",
    "jobDescription": "Experience in Spring Boot, distributed systems, and PostgreSQL.",
    "location": "Mountain View, CA / Remote",
    "jobType": "FULL_TIME",
    "salaryRange": "$180,000 - $220,000",
    "applicationDate": "2026-11-20",
    "applicationDeadline": "2026-12-15",
    "status": "APPLIED",
    "jobUrl": "https://careers.google.com/jobs/12345",
    "notes": "Referred by John."
  }
  ```
- **Response**: `201 Created`

### 2.2 List Applications (Search, Filter & Pagination)
- **Method**: `GET`
- **Path**: `/api/applications`
- **Auth**: Bearer Token
- **Query Parameters**:
  - `page`: Page index (default: `0`)
  - `size`: Page size (default: `10`)
  - `sortBy`: Field to sort (`applicationDate`, `createdAt`, `companyName`)
  - `direction`: `asc` or `desc`
  - `search`: Keyword matching company, role, or description
  - `status`: Filter by status (`APPLIED`, `SHORTLISTED`, `INTERVIEW`, `OFFERED`, `REJECTED`, `WITHDRAWN`)
  - `jobType`: Filter by job type (`FULL_TIME`, `CONTRACT`, `REMOTE`, etc.)
- **Response**: `200 OK` (returns `PagedResponse<ApplicationResponse>`)

### 2.3 Get Application by ID
- **Method**: `GET`
- **Path**: `/api/applications/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK`

### 2.4 Update Application
- **Method**: `PUT`
- **Path**: `/api/applications/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK`

### 2.5 Quick Status Update
- **Method**: `PATCH`
- **Path**: `/api/applications/{id}/status`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "status": "INTERVIEW"
  }
  ```
- **Response**: `200 OK`

### 2.6 Delete Application
- **Method**: `DELETE`
- **Path**: `/api/applications/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK`

---

## 3. Resume Management Endpoints (`/api/resumes`)

### 3.1 Upload Resume PDF
- **Method**: `POST`
- **Path**: `/api/resumes/upload`
- **Auth**: Bearer Token
- **Content-Type**: `multipart/form-data`
- **Form Data**:
  - `file`: PDF binary (validated magic bytes `%PDF-`, max 10MB)
  - `setActive`: boolean (optional, default: `true`)
- **Response**: `201 Created`

### 3.2 List Resumes
- **Method**: `GET`
- **Path**: `/api/resumes`
- **Auth**: Bearer Token
- **Response**: `200 OK` (list of user's uploaded resumes with version and active status)

### 3.3 Get Active Resume
- **Method**: `GET`
- **Path**: `/api/resumes/active`
- **Auth**: Bearer Token
- **Response**: `200 OK`

### 3.4 Download Resume PDF
- **Method**: `GET`
- **Path**: `/api/resumes/{id}/download`
- **Auth**: Bearer Token
- **Response**: Binary stream (`application/pdf`) with `Content-Disposition: inline`

### 3.5 Activate Resume Version
- **Method**: `PATCH`
- **Path**: `/api/resumes/{id}/activate`
- **Auth**: Bearer Token
- **Response**: `200 OK`

### 3.6 Delete Resume
- **Method**: `DELETE`
- **Path**: `/api/resumes/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK` (automatically promotes previous version to active if active was deleted)

---

## 4. AI Resume Matcher & Advisor (`/api/ai`)

### 4.1 Dual-Engine Resume Match
- **Method**: `POST`
- **Path**: `/api/ai/match`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "applicationId": 10,
    "resumeId": null,
    "jobDescription": null,
    "resumeText": null
  }
  ```
- **Response**: `200 OK`
  ```json
  {
    "success": true,
    "data": {
      "overallScore": 88,
      "skillMatchScore": 92,
      "semanticScore": 85,
      "matchedSkills": ["Java", "Spring Boot", "PostgreSQL", "Docker"],
      "missingSkills": ["Kubernetes", "Kafka"],
      "strengths": ["Strong Java 21 and Spring Data JPA background."],
      "improvements": ["Add concrete metrics on distributed cache throughput."],
      "aiAssisted": true,
      "disclaimer": "AI recommendations are advisory..."
    }
  }
  ```

### 4.2 Quick Resume Tips
- **Method**: `POST`
- **Path**: `/api/ai/resume-tips`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "jobDescription": "Looking for Senior Java Engineer..."
  }
  ```
- **Response**: `200 OK`

---

## 5. AI Interview Preparation Endpoints (`/api/interview-prep`)

### 5.1 Generate Interview Questions
- **Method**: `POST`
- **Path**: `/api/interview-prep/generate`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "category": "JAVA",
    "difficulty": "MID",
    "count": 5,
    "applicationId": 10,
    "jobDescription": null
  }
  ```
- **Response**: `200 OK` (list of `QuestionDto` with questions, criteria, sample answers, and explanations)

### 5.2 Bookmark / Save Question
- **Method**: `POST`
- **Path**: `/api/interview-prep/questions`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "applicationId": 10,
    "question": "Explain JVM Garbage Collection algorithms and trade-offs.",
    "category": "JAVA",
    "difficulty": "SENIOR",
    "expectedKeyPoints": ["Generational hypothesis", "G1 vs ZGC", "Stop-the-world pauses"],
    "sampleAnswer": "JVM separates the heap into Young and Old generations...",
    "explanation": "ZGC achieves sub-millisecond pauses using colored pointers.",
    "userNotes": "Review before Google round."
  }
  ```
- **Response**: `201 Created`

### 5.3 Retrieve Study Bank Questions
- **Method**: `GET`
- **Path**: `/api/interview-prep/questions`
- **Auth**: Bearer Token
- **Query Parameters**:
  - `category`: Filter by category (`JAVA`, `SPRING_BOOT`, `SQL`, etc.)
  - `bookmarked`: `true`
  - `mastered`: `true` or `false`
- **Response**: `200 OK`

### 5.4 Update Mastery or Notes
- **Method**: `PATCH`
- **Path**: `/api/interview-prep/questions/{id}`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "isMastered": true,
    "userNotes": "Reviewed on 2026-11-27. Confident in G1 and ZGC comparison."
  }
  ```
- **Response**: `200 OK`

### 5.5 Delete Saved Question
- **Method**: `DELETE`
- **Path**: `/api/interview-prep/questions/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK`

### 5.6 Get Candidate Study Statistics
- **Method**: `GET`
- **Path**: `/api/interview-prep/stats`
- **Auth**: Bearer Token
- **Response**: `200 OK`
  ```json
  {
    "success": true,
    "data": {
      "totalSaved": 12,
      "masteredCount": 9,
      "needsPracticeCount": 3,
      "masteryPercentage": 75
    }
  }
  ```

---

## 6. Interview Management Endpoints (`/api/interviews`)

### 6.1 Schedule Interview Round
- **Method**: `POST`
- **Path**: `/api/interviews`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "applicationId": 10,
    "companyName": "Google",
    "jobRole": "Senior Java Engineer",
    "interviewType": "TECHNICAL",
    "status": "SCHEDULED",
    "interviewDate": "2026-12-05T14:30:00",
    "location": "https://meet.google.com/xyz-abcd-efg",
    "interviewerNames": "Jane Doe (Staff Engineer)",
    "notes": "Prepare concurrency and distributed caching questions."
  }
  ```
- **Response**: `201 Created`

### 6.2 Retrieve Interviews
- **Method**: `GET`
- **Path**: `/api/interviews`
- **Auth**: Bearer Token
- **Query Parameters**:
  - `upcoming`: `true` (future rounds) or `false` (past rounds)
  - `status`: `SCHEDULED`, `COMPLETED`, `CANCELLED`, `RESCHEDULED`
- **Response**: `200 OK`

### 6.3 Get Interview by ID
- **Method**: `GET`
- **Path**: `/api/interviews/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK`

### 6.4 Update Interview Round
- **Method**: `PUT`
- **Path**: `/api/interviews/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK`

### 6.5 Fast Status & Post-Interview Feedback Update
- **Method**: `PATCH`
- **Path**: `/api/interviews/{id}/status`
- **Auth**: Bearer Token
- **Request Body**:
  ```json
  {
    "status": "COMPLETED",
    "feedback": "Deep dive into Spring bean scopes and thread safety. Solved the coding question in 25 mins.",
    "rating": 5
  }
  ```
- **Response**: `200 OK`

### 6.6 Delete Interview Round
- **Method**: `DELETE`
- **Path**: `/api/interviews/{id}`
- **Auth**: Bearer Token
- **Response**: `200 OK`

---

## 7. Dashboard Analytics Endpoint (`/api/dashboard`)

### 7.1 Real-Time Candidate Analytics
- **Method**: `GET`
- **Path**: `/api/dashboard/stats`
- **Auth**: Bearer Token
- **Response**: `200 OK`
  ```json
  {
    "success": true,
    "message": "Dashboard metrics retrieved successfully",
    "data": {
      "totalApplications": 15,
      "applicationsByStatus": {
        "APPLIED": 6,
        "SHORTLISTED": 3,
        "INTERVIEW": 4,
        "OFFERED": 1,
        "REJECTED": 1,
        "WITHDRAWN": 0
      },
      "interviewRate": 33,
      "offerRate": 7,
      "totalResumes": 2,
      "activeResumeFileName": "Alice_Backend_Resume_v2.pdf",
      "activeResumeVersion": 2,
      "upcomingInterviewsCount": 2,
      "upcomingInterviews": [ ... ],
      "totalSavedQuestions": 14,
      "masteredQuestionsCount": 10,
      "questionMasteryPercentage": 71,
      "recentApplications": [ ... ]
    }
  }
  ```
