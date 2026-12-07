# HireFlow — Database Design Documentation

## 1. Overview

HireFlow uses **PostgreSQL** with a fully normalized **3NF relational schema** designed for ACID transactions, referential integrity, auditability, and fast query performance on high-read endpoints (job search, applicant screening, analytics).

All tables use `BIGSERIAL` / identity `BIGINT` primary keys and UTC-consistent timestamps (`TIMESTAMP WITH TIME ZONE` / `OffsetDateTime` or `LocalDateTime`).

---

## 2. Table Specifications

### 2.1 Core Identity & Security
1. **`users`**
   - Columns: `id (PK)`, `email (UNIQUE, NOT NULL)`, `password_hash (NOT NULL)`, `full_name (NOT NULL)`, `role (ADMIN | RECRUITER | CANDIDATE)`, `account_status (ACTIVE | SUSPENDED | PENDING)`, `created_at`, `updated_at`.
   - Indexes: `idx_users_email`, `idx_users_role_status`.
2. **`refresh_tokens`**
   - Columns: `id (PK)`, `user_id (FK -> users.id)`, `token (UNIQUE, NOT NULL)`, `expires_at (NOT NULL)`, `revoked (BOOLEAN DEFAULT FALSE)`, `created_at`.
   - Indexes: `idx_refresh_tokens_token`, `idx_refresh_tokens_user_id`.

### 2.2 Candidate Domain
3. **`candidates`**
   - Columns: `id (PK)`, `user_id (FK -> users.id, UNIQUE)`, `phone`, `location`, `headline`, `summary`, `total_experience_years`, `linkedin_url`, `github_url`, `portfolio_url`, `active_resume_id`, `created_at`, `updated_at`.
   - Indexes: `idx_candidates_user_id`, `idx_candidates_location`.
4. **`skills`** & **`candidate_skills`**
   - `skills`: `id (PK)`, `name`, `normalized_name (UNIQUE)`, `created_at`.
   - `candidate_skills`: `id (PK)`, `candidate_id (FK -> candidates.id)`, `skill_id (FK -> skills.id)`, `proficiency_level (BEGINNER | INTERMEDIATE | ADVANCED | EXPERT)`, `years_of_experience`, `created_at`.
   - Constraints: `UNIQUE (candidate_id, skill_id)`.
5. **`candidate_education`**
   - Columns: `id (PK)`, `candidate_id (FK -> candidates.id)`, `institution`, `degree`, `field_of_study`, `start_year`, `end_year`, `grade`, `description`, `created_at`, `updated_at`.
6. **`candidate_experience`**
   - Columns: `id (PK)`, `candidate_id (FK -> candidates.id)`, `company_name`, `job_title`, `location`, `start_date`, `end_date`, `is_current`, `description`, `created_at`, `updated_at`.
7. **`candidate_projects`** *(supports full Section 5 candidate portfolio)*
   - Columns: `id (PK)`, `candidate_id (FK -> candidates.id)`, `title`, `tech_stack`, `description`, `project_url`, `start_date`, `end_date`, `created_at`, `updated_at`.
8. **`candidate_certifications`** *(supports full Section 5 candidate certifications)*
   - Columns: `id (PK)`, `candidate_id (FK -> candidates.id)`, `name`, `issuing_organization`, `issue_date`, `expiry_date`, `credential_id`, `credential_url`, `created_at`, `updated_at`.
9. **`resumes`**
   - Columns: `id (PK)`, `candidate_id (FK -> candidates.id)`, `original_filename`, `stored_filename`, `storage_key (UNIQUE)`, `content_type`, `file_size_bytes`, `checksum_sha256`, `is_active`, `uploaded_at`, `updated_at`.
   - Indexes: `idx_resumes_candidate_active (candidate_id, is_active)`.

### 2.3 Company, Recruiter & Job Domain
10. **`companies`**
    - Columns: `id (PK)`, `name (UNIQUE)`, `slug (UNIQUE)`, `industry`, `company_size`, `website`, `headquarters`, `description`, `logo_url`, `verification_status (PENDING | VERIFIED | REJECTED)`, `verified_at`, `verified_by_user_id (FK -> users.id)`, `created_at`, `updated_at`.
    - Indexes: `idx_companies_verification_status`.
11. **`recruiters`**
    - Columns: `id (PK)`, `user_id (FK -> users.id, UNIQUE)`, `company_id (FK -> companies.id)`, `job_title`, `phone`, `department`, `is_primary_contact`, `created_at`, `updated_at`.
    - Indexes: `idx_recruiters_company_id`.
12. **`jobs`**
    - Columns: `id (PK)`, `company_id (FK -> companies.id)`, `recruiter_id (FK -> recruiters.id)`, `title`, `description`, `responsibilities`, `qualifications`, `location`, `employment_type (FULL_TIME | PART_TIME | CONTRACT | INTERNSHIP)`, `work_mode (ONSITE | REMOTE | HYBRID)`, `min_experience_years`, `max_experience_years`, `salary_min`, `salary_max`, `salary_currency`, `application_deadline`, `status (DRAFT | OPEN | PAUSED | CLOSED | ARCHIVED)`, `openings_count`, `created_at`, `updated_at`.
    - Indexes:
      - `idx_jobs_status_created (status, created_at)`
      - `idx_jobs_company_id (company_id)`
      - `idx_jobs_recruiter_id (recruiter_id)`
      - `idx_jobs_location (location)`
      - `idx_jobs_employment_type (employment_type)`
      - `idx_jobs_work_mode (work_mode)`
      - `idx_jobs_min_exp (min_experience_years)`
13. **`job_skills`**
    - Columns: `id (PK)`, `job_id (FK -> jobs.id)`, `skill_id (FK -> skills.id)`, `is_required (BOOLEAN DEFAULT TRUE)`.
    - Constraints: `UNIQUE (job_id, skill_id)`.
    - Indexes: `idx_job_skills_job_id (job_id)`, `idx_job_skills_skill_id (skill_id)`.

### 2.4 Application, Interview & Notification Domain
14. **`applications`**
    - Columns: `id (PK)`, `job_id (FK -> jobs.id)`, `candidate_id (FK -> candidates.id)`, `resume_id`, `cover_letter`, `status (APPLIED | UNDER_REVIEW | SHORTLISTED | INTERVIEW_SCHEDULED | SELECTED | REJECTED | WITHDRAWN)`, `internal_notes`, `applied_at`, `updated_at`.
    - Constraints: `UNIQUE (job_id, candidate_id)`.
    - Indexes: `idx_applications_job_status (job_id, status)`, `idx_applications_candidate_id (candidate_id)`, `idx_applications_applied_at (applied_at)`.
15. **`application_status_history`**
    - Columns: `id (PK)`, `application_id (FK -> applications.id)`, `from_status`, `to_status`, `changed_by_user_id (FK -> users.id)`, `remarks`, `changed_at`.
    - Indexes: `idx_app_history_app_id (application_id, changed_at)`.
16. **`interviews`**
    - Columns: `id (PK)`, `application_id (FK -> applications.id)`, `scheduled_by_recruiter_id (FK -> recruiters.id)`, `title`, `interview_type (TECHNICAL | HR | MANAGERIAL | ONLINE | OFFLINE)`, `scheduled_at`, `duration_minutes`, `meeting_link`, `location_details`, `interviewer_name`, `interviewer_email`, `status (SCHEDULED | RESCHEDULED | COMPLETED | CANCELLED)`, `notes`, `created_at`, `updated_at`.
    - Indexes: `idx_interviews_application_id`, `idx_interviews_scheduled_at`, `idx_interviews_status`.
17. **`interview_feedback`**
    - Columns: `id (PK)`, `interview_id (FK -> interviews.id)`, `submitted_by_user_id (FK -> users.id)`, `technical_score (1-5)`, `communication_score (1-5)`, `problem_solving_score (1-5)`, `overall_rating (1-5)`, `recommendation (STRONG_HIRE | HIRE | HOLD | NO_HIRE)`, `comments`, `created_at`, `updated_at`.
    - Constraints: `UNIQUE (interview_id, submitted_by_user_id)`.
18. **`notifications`**
    - Columns: `id (PK)`, `recipient_user_id (FK -> users.id)`, `type`, `title`, `message`, `reference_type`, `reference_id`, `is_read`, `read_at`, `email_dispatched`, `created_at`.
    - Indexes: `idx_notifications_recipient_read (recipient_user_id, is_read, created_at DESC)`.
19. **`admin_audit_logs`**
    - Columns: `id (PK)`, `admin_user_id`, `admin_email`, `action`, `target_type`, `target_id`, `remarks`, `created_at`.
    - Indexes: `idx_admin_audit_created (created_at)`, `idx_admin_audit_target (target_type, target_id)`.

---

## 3. Cascade & Deletion Policy

- **Profile Sub-entities (`candidate_skills`, `candidate_education`, `candidate_experience`, `candidate_projects`, `candidate_certifications`):** `CascadeType.ALL` + `orphanRemoval = true` from `Candidate`.
- **Applications & Audits:** Soft-state transitions (`WITHDRAWN`, `CLOSED`) are preferred over hard deletes to preserve audit history (`application_status_history`) and compliance records.
- **Jobs:** Deleting a job is blocked if active applications exist unless closed; recruiters close jobs (`status = CLOSED`) or delete draft/unapplied jobs cleanly.
- **Resumes:** Replacing a resume marks older records `is_active = false` while keeping the file reference for existing `applications` (`applications.resume_id`), unless the candidate explicitly deletes an unreferenced resume.

---

## 4. Indexing & Query Optimization Strategy

- **Composite indexes** on `(status, created_at DESC)` and `(job_id, status)` avoid full table scans on public job boards and recruiter applicant pipelines.
- **JPA Specifications (`JobSpecification`)** build dynamic `WHERE` predicates with `JOIN` on `job_required_skills` and `LOWER(...) LIKE` filters, paired with Spring Data `Pageable` for deterministic pagination and sorting.
- **Future `pgvector` Extension:** Adding `resume_embedding vector(768)` and `job_embedding vector(768)` with HNSW indexes requires zero breaking changes to existing relational tables.
