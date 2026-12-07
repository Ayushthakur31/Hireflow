# HireFlow — Entity Relationship (ER) Diagram

## 1. Visual ER Diagram (Mermaid)

```mermaid
erDiagram
    users ||--o| candidates : "has profile"
    users ||--o| recruiters : "has profile"
    users ||--o{ refresh_tokens : "owns"
    users ||--o{ notifications : "receives"
    users ||--o{ application_status_history : "changed by"
    users ||--o{ interview_feedback : "submitted by"

    companies ||--o{ recruiters : "employs"
    companies ||--o{ jobs : "posts"

    candidates ||--o{ candidate_skills : "possesses"
    candidates ||--o{ candidate_education : "completed"
    candidates ||--o{ candidate_experience : "worked"
    candidates ||--o{ candidate_projects : "built"
    candidates ||--o{ candidate_certifications : "earned"
    candidates ||--o{ resumes : "uploads"
    candidates ||--o{ applications : "submits"

    recruiters ||--o{ jobs : "manages"
    recruiters ||--o{ interviews : "schedules"

    jobs ||--o{ job_skills : "requires/prefers"
    skills ||--o{ job_skills : "tagged on"
    skills ||--o{ candidate_skills : "mapped to"
    jobs ||--o{ applications : "receives"

    resumes ||--o{ applications : "attached to"

    applications ||--o{ application_status_history : "tracks"
    applications ||--o{ interviews : "leads to"

    interviews ||--o{ interview_feedback : "collects"

    users {
        bigint id PK
        varchar email UK
        varchar password_hash
        varchar full_name
        varchar role
        varchar account_status
        timestamp created_at
        timestamp updated_at
    }

    refresh_tokens {
        bigint id PK
        bigint user_id FK
        varchar token UK
        timestamp expires_at
        boolean revoked
        timestamp created_at
    }

    companies {
        bigint id PK
        varchar name UK
        varchar slug UK
        varchar industry
        varchar company_size
        varchar website
        varchar headquarters
        text description
        varchar logo_url
        varchar verification_status
        timestamp verified_at
        bigint verified_by_user_id FK
        timestamp created_at
        timestamp updated_at
    }

    candidates {
        bigint id PK
        bigint user_id FK,UK
        varchar phone
        varchar location
        varchar headline
        text summary
        integer total_experience_years
        varchar linkedin_url
        varchar github_url
        varchar portfolio_url
        bigint active_resume_id
        timestamp created_at
        timestamp updated_at
    }

    recruiters {
        bigint id PK
        bigint user_id FK,UK
        bigint company_id FK
        varchar job_title
        varchar phone
        varchar department
        boolean is_primary_contact
        timestamp created_at
        timestamp updated_at
    }

    jobs {
        bigint id PK
        bigint company_id FK
        bigint recruiter_id FK
        varchar title
        text description
        text responsibilities
        text qualifications
        varchar location
        varchar employment_type
        varchar work_mode
        integer min_experience_years
        integer max_experience_years
        numeric salary_min
        numeric salary_max
        varchar salary_currency
        date application_deadline
        varchar status
        integer openings_count
        timestamp created_at
        timestamp updated_at
    }

    skills {
        bigint id PK
        varchar name
        varchar normalized_name UK
        timestamp created_at
    }

    job_skills {
        bigint id PK
        bigint job_id FK
        bigint skill_id FK
        boolean is_required
    }

    resumes {
        bigint id PK
        bigint candidate_id FK
        varchar original_filename
        varchar stored_filename
        varchar storage_key UK
        varchar content_type
        bigint file_size_bytes
        varchar checksum_sha256
        boolean is_active
        timestamp uploaded_at
        timestamp updated_at
    }

    applications {
        bigint id PK
        bigint job_id FK
        bigint candidate_id FK
        bigint resume_id
        text cover_letter
        varchar status
        text internal_notes
        timestamp applied_at
        timestamp updated_at
    }

    application_status_history {
        bigint id PK
        bigint application_id FK
        varchar from_status
        varchar to_status
        bigint changed_by_user_id FK
        text remarks
        timestamp changed_at
    }

    interviews {
        bigint id PK
        bigint application_id FK
        bigint scheduled_by_recruiter_id FK
        varchar title
        varchar interviewer_name
        varchar interviewer_email
        timestamp scheduled_at
        integer duration_minutes
        varchar interview_type
        varchar meeting_link
        varchar location_details
        varchar status
        text notes
        timestamp created_at
        timestamp updated_at
    }

    interview_feedback {
        bigint id PK
        bigint interview_id FK
        bigint submitted_by_user_id FK
        integer technical_score
        integer communication_score
        integer problem_solving_score
        integer overall_rating
        varchar recommendation
        text comments
        timestamp created_at
        timestamp updated_at
    }

    notifications {
        bigint id PK
        bigint recipient_user_id FK
        varchar type
        varchar title
        text message
        varchar reference_type
        bigint reference_id
        boolean is_read
        timestamp read_at
        boolean email_dispatched
        timestamp created_at
    }

    admin_audit_logs {
        bigint id PK
        bigint admin_user_id
        varchar admin_email
        varchar action
        varchar target_type
        bigint target_id
        text remarks
        timestamp created_at
    }

    candidate_skills {
        bigint id PK
        bigint candidate_id FK
        bigint skill_id FK
        varchar proficiency_level
        integer years_of_experience
        timestamp created_at
    }

    candidate_education {
        bigint id PK
        bigint candidate_id FK
        varchar institution
        varchar degree
        varchar field_of_study
        integer start_year
        integer end_year
        varchar grade
        text description
        timestamp created_at
        timestamp updated_at
    }

    candidate_experience {
        bigint id PK
        bigint candidate_id FK
        varchar company_name
        varchar job_title
        varchar location
        date start_date
        date end_date
        boolean is_current
        text description
        timestamp created_at
        timestamp updated_at
    }

    candidate_projects {
        bigint id PK
        bigint candidate_id FK
        varchar title
        varchar tech_stack
        text description
        varchar project_url
        date start_date
        date end_date
        timestamp created_at
        timestamp updated_at
    }

    candidate_certifications {
        bigint id PK
        bigint candidate_id FK
        varchar name
        varchar issuing_organization
        date issue_date
        date expiry_date
        varchar credential_id
        varchar credential_url
        timestamp created_at
        timestamp updated_at
    }
```

---

## 2. Key Relationship Summary

| Relationship | Cardinality | Integrity Rule |
|---|---|---|
| `users` -> `candidates` | 1 : 0..1 | `candidates.user_id` UNIQUE FK (`ON DELETE CASCADE`) |
| `users` -> `recruiters` | 1 : 0..1 | `recruiters.user_id` UNIQUE FK (`ON DELETE CASCADE`) |
| `companies` -> `recruiters` | 1 : N | `recruiters.company_id` FK (`ON DELETE RESTRICT`) |
| `companies` -> `jobs` | 1 : N | `jobs.company_id` FK (`ON DELETE CASCADE`) |
| `recruiters` -> `jobs` | 1 : N | `jobs.recruiter_id` FK |
| `jobs` + `candidates` -> `applications` | N : M (via `applications`) | UNIQUE `(job_id, candidate_id)` prevents duplicate applications |
| `applications` -> `application_status_history` | 1 : N | Immutable audit trail of every status change |
| `applications` -> `interviews` | 1 : N | Supports multi-round interviews (Technical, Managerial, HR) |
| `interviews` -> `interview_feedback` | 1 : N | Structured interviewer rubrics and recommendations |
| `candidates` -> `resumes` | 1 : N | Tracks active + historical resumes; `applications.resume_id` pins the submitted snapshot |
