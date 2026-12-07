# HireFlow — REST API Specification

Base URL: `/api/v1`  
Interactive Swagger UI: `/swagger-ui.html`  
OpenAPI 3 Spec JSON: `/v3/api-docs`

All endpoints return JSON wrapped in `ApiResponse<T>`:
```json
{
  "success": true,
  "message": "Operation completed",
  "data": { },
  "timestamp": "2026-11-29T18:30:00Z"
}
```

Error responses return `ErrorResponse`:
```json
{
  "success": false,
  "status": 400,
  "error": "Validation Failed",
  "message": "Invalid input parameters",
  "path": "/api/v1/jobs",
  "validationErrors": { "title": "must not be blank" },
  "timestamp": "2026-11-29T18:30:00Z"
}
```

---

## 1. Authentication (`/api/v1/auth`)

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/v1/auth/register` | Public | Register `CANDIDATE` or `RECRUITER` (with optional company creation/selection) |
| `POST` | `/api/v1/auth/login` | Public | Authenticate with email + password, returns JWT access token + refresh token + user summary |
| `POST` | `/api/v1/auth/refresh` | Public | Rotate refresh token and issue a new JWT access token |
| `POST` | `/api/v1/auth/logout` | Authenticated | Revoke user refresh token(s) |
| `GET` | `/api/v1/auth/me` | Authenticated | Return current authenticated user identity and role |

---

## 2. Candidate Management (`/api/v1/candidates`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/candidates/me` | `CANDIDATE` | Get full authenticated candidate profile (skills, education, experience, projects, certifications, active resume) |
| `PUT` | `/api/v1/candidates/me` | `CANDIDATE` | Update candidate core profile details and social/portfolio links |
| `POST` / `PUT` / `DELETE` | `/api/v1/candidates/me/skills` (`/{skillId}`) | `CANDIDATE` | Add/update, bulk replace, or remove candidate skills |
| `POST` / `PUT` / `DELETE` | `/api/v1/candidates/me/education` (`/{eduId}`) | `CANDIDATE` | Add, update, or delete education entries |
| `POST` / `PUT` / `DELETE` | `/api/v1/candidates/me/experience` (`/{expId}`) | `CANDIDATE` | Add, update, or delete work experience entries |
| `POST` / `PUT` / `DELETE` | `/api/v1/candidates/me/projects` (`/{projectId}`) | `CANDIDATE` | Add, update, or delete project entries |
| `POST` / `PUT` / `DELETE` | `/api/v1/candidates/me/certifications` (`/{certId}`) | `CANDIDATE` | Add, update, or delete certification entries |
| `GET` | `/api/v1/candidates/{id}` | `RECRUITER`, `ADMIN` | View candidate profile by ID |

---

## 3. Recruiter & Company Management (`/api/v1/recruiters`, `/api/v1/companies`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/api/v1/recruiters` | `RECRUITER` | Create recruiter profile if absent |
| `GET` | `/api/v1/recruiters/me` | `RECRUITER` | Get recruiter profile and linked company summary |
| `PUT` | `/api/v1/recruiters/me` | `RECRUITER` | Update recruiter profile |
| `PATCH` | `/api/v1/recruiters/me/designation` | `RECRUITER` | Update job title and department |
| `PATCH` | `/api/v1/recruiters/me/company` | `RECRUITER` | Associate recruiter with an existing company |
| `GET` | `/api/v1/recruiters/company` (`/{companyId}`) | `RECRUITER`, `ADMIN` | List company-associated recruiters |
| `GET` | `/api/v1/recruiters/{id}` | `RECRUITER` (same company), `ADMIN` | Get recruiter profile by ID |
| `POST` | `/api/v1/companies` | `RECRUITER`, `ADMIN` | Create a new company profile and link recruiter if unlinked |
| `GET` | `/api/v1/companies` | Public | List/search companies (`keyword`, `verifiedOnly`) |
| `GET` | `/api/v1/companies/my` | `RECRUITER` | Get current recruiter's company profile |
| `GET` | `/api/v1/companies/{id}` | Public | Get company details |
| `PUT` | `/api/v1/companies/{id}` | `RECRUITER` (own), `ADMIN` | Update company profile |
| `PATCH` | `/api/v1/companies/{id}/logo` | `RECRUITER` (own), `ADMIN` | Update company logo URL |
| `POST` | `/api/v1/companies/{id}/verification-request` | `RECRUITER` (own), `ADMIN` | Submit/resubmit company verification request |
| `GET` | `/api/v1/companies/{id}/verification-status` | `RECRUITER` (own), `ADMIN` | View company verification status |

---

## 4. Job Management (`/api/v1/jobs`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/api/v1/jobs` | `RECRUITER` | Create a new job posting for recruiter's company |
| `GET` | `/api/v1/jobs` | Public | List published (`OPEN`) jobs with pagination & sorting |
| `GET` | `/api/v1/jobs/search` | Public | Search/filter published jobs (`keyword`, `skills`, `location`, `employmentType`, `workMode`, `minExperience`, `maxExperience`, `minSalary`, `maxSalary`, `companyId`) |
| `GET` | `/api/v1/jobs/{id}` | Public (`OPEN`) / Company Recruiter & Admin | Get job details |
| `PATCH` | `/api/v1/jobs/{id}` | `RECRUITER` (own company), `ADMIN` | Partial update of job details & skills |
| `DELETE` | `/api/v1/jobs/{id}` | `RECRUITER` (own company), `ADMIN` | Archive job posting (`status -> ARCHIVED`) |
| `PATCH` | `/api/v1/jobs/{id}/publish` | `RECRUITER` (own company), `ADMIN` | Publish job (`status -> OPEN`) |
| `PATCH` | `/api/v1/jobs/{id}/close` | `RECRUITER` (own company), `ADMIN` | Close job (`status -> CLOSED`) |
| `GET` | `/api/v1/jobs/recruiter/me` | `RECRUITER` | List jobs created by current recruiter |
| `GET` | `/api/v1/jobs/company/{companyId}` | `RECRUITER` (own company), `ADMIN` | List all jobs belonging to a company |

---

## 5. Application Management (`/api/v1/applications`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/api/v1/applications` | `CANDIDATE` | Apply to an `OPEN` job (duplicate-protected, deadline-validated) |
| `GET` | `/api/v1/applications/me` | `CANDIDATE` | Paginated list of candidate's submitted applications |
| `GET` | `/api/v1/applications/{id}` | `CANDIDATE` (own), `RECRUITER` (own company), `ADMIN` | Get full application detail + status history timeline (`internalNotes` hidden from candidates) |
| `GET` | `/api/v1/applications/job/{jobId}` | `RECRUITER` (own company), `ADMIN` | Paginated applicants list for a specific job (optional `status` filter) |
| `PATCH` | `/api/v1/applications/{id}/status` | `RECRUITER` (own company), `ADMIN` | Transition application status & append `application_status_history` |
| `PATCH` | `/api/v1/applications/{id}/withdraw` | `CANDIDATE` (own) | Withdraw application when not in terminal state |
| `GET` | `/api/v1/applications/{id}/history` | `CANDIDATE` (own), `RECRUITER` (own company), `ADMIN` | View application status transition history |

---

## 6. Resume Management (`/api/v1/resumes`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/api/v1/resumes/upload` | `CANDIDATE` | Multipart PDF/DOCX upload (`max 5MB`), validates extension, MIME, and magic bytes; optionally sets as primary |
| `GET` | `/api/v1/resumes/my` | `CANDIDATE` | List candidate's uploaded resumes & metadata |
| `PATCH` | `/api/v1/resumes/{id}/primary` | `CANDIDATE` | Set selected resume as candidate's primary active resume |
| `GET` | `/api/v1/resumes/{id}` | `CANDIDATE` (own), `RECRUITER` (applicant to own company), `ADMIN` | Secure binary download (`Content-Disposition: attachment`) |
| `DELETE` | `/api/v1/resumes/{id}` | `CANDIDATE` (own), `ADMIN` | Delete unreferenced resume metadata and file |

---

## 7. Interview Management (`/api/v1/interviews`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `POST` | `/api/v1/interviews` | `RECRUITER` | Schedule interview for an application (auto-transitions eligible applications to `INTERVIEW_SCHEDULED`) |
| `GET` | `/api/v1/interviews/me` | `CANDIDATE`, `RECRUITER` | Paginated interviews for current candidate or recruiter's company |
| `GET` | `/api/v1/interviews/upcoming` | `CANDIDATE`, `RECRUITER` | List upcoming `SCHEDULED`/`RESCHEDULED` interviews |
| `GET` | `/api/v1/interviews/{id}` | `CANDIDATE` (own), `RECRUITER` (own company), `ADMIN` | View interview details |
| `PATCH` | `/api/v1/interviews/{id}` | `RECRUITER` (own company), `ADMIN` | Reschedule or update interview details/status |
| `PATCH` | `/api/v1/interviews/{id}/cancel` | `RECRUITER` (own company), `ADMIN` | Cancel an interview and notify candidate |
| `POST` | `/api/v1/interviews/{id}/feedback` | `RECRUITER` (own company), `ADMIN` | Submit or update interviewer evaluation feedback |
| `GET` | `/api/v1/interviews/{id}/feedback` | `RECRUITER` (own company), `ADMIN` | View structured interview feedback |

---

## 8. Notifications (`/api/v1/notifications`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/notifications/me` | Authenticated | Paginated notifications for current user |
| `GET` | `/api/v1/notifications/me/unread` | Authenticated | List unread notifications for current user |
| `GET` | `/api/v1/notifications/me/unread-count` | Authenticated | Get unread notification counter |
| `PATCH` | `/api/v1/notifications/{id}/read` | Authenticated (owner) | Mark single notification as read |
| `PATCH` | `/api/v1/notifications/me/read-all` | Authenticated | Mark all unread notifications as read |
| `DELETE` | `/api/v1/notifications/{id}` | Authenticated (owner) | Delete a notification owned by current user |

---

## 9. Analytics (`/api/v1/analytics`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/analytics/candidate` | `CANDIDATE` | Candidate application totals, status breakdown, upcoming interviews, and 14-day activity |
| `GET` | `/api/v1/analytics/recruiter` | `RECRUITER` | Company recruitment funnel, conversion rates, job-wise stats, and interview counts |
| `GET` | `/api/v1/analytics/admin` | `ADMIN` | Platform-wide users, companies, jobs, applications, and 14-day registration/application trends |

---

## 10. Admin Governance (`/api/v1/admin`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/admin/dashboard` | `ADMIN` | Platform analytics summary + latest admin audit logs |
| `GET` | `/api/v1/admin/users` | `ADMIN` | Search and filter platform users (`keyword`, `role`, `accountStatus`) |
| `GET` | `/api/v1/admin/users/{id}` | `ADMIN` | View user details by ID |
| `PATCH` | `/api/v1/admin/users/{id}/activate` | `ADMIN` | Activate a user account |
| `PATCH` | `/api/v1/admin/users/{id}/deactivate` | `ADMIN` | Suspend a user account (self-deactivation blocked) & revoke refresh tokens |
| `GET` | `/api/v1/admin/companies` | `ADMIN` | List/search companies (`keyword`, `status`) |
| `PATCH` | `/api/v1/admin/companies/{id}/verify` | `ADMIN` | Verify a company and notify recruiters |
| `PATCH` | `/api/v1/admin/companies/{id}/reject` | `ADMIN` | Reject a company verification request and notify recruiters |
| `GET` | `/api/v1/admin/jobs` | `ADMIN` | Monitor all job postings across the platform |
| `PATCH` | `/api/v1/admin/jobs/{id}/close` | `ADMIN` | Moderate and close a job posting |
| `GET` | `/api/v1/admin/applications` | `ADMIN` | Monitor all job applications across the platform |

---

## 11. AI Extension Endpoints (`/api/v1/ai`)

| Method | Endpoint | Roles | Description |
|---|---|---|---|
| `GET` | `/api/v1/ai/capabilities` | Authenticated | Active AI provider status, ethical guardrails, and available features |
| `POST` | `/api/v1/ai/resumes/{resumeId}/parse` | `CANDIDATE` (own), `ADMIN` | Extract structured sections from a stored PDF/DOCX resume for review |
| `POST` | `/api/v1/ai/resumes/parse-upload` | `CANDIDATE` | Extract structured sections from an uploaded PDF/DOCX resume for review |
| `POST` | `/api/v1/ai/match` | Authenticated | Compute transparent skill/experience match score and skill gap suggestions |
| `GET` | `/api/v1/ai/jobs/{jobId}/rank-candidates` | `RECRUITER` (own company), `ADMIN` | Explainable advisory ranking of job applicants |
| `POST` | `/api/v1/ai/jobs/generate-description` | `RECRUITER`, `ADMIN` | Generate editable structured job description draft |
| `POST` | `/api/v1/ai/interviews/generate-questions` | `RECRUITER`, `ADMIN` | Generate technical, behavioral, problem-solving, and situational interview questions |
 
 