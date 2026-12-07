# HireFlow — Phased Implementation Plan

This plan defines the exact module-by-module execution order following our architecture, ER schema, and API specification.

## Phase 1: Foundation, Security, Candidate & Recruiter Core
1. **Maven & Spring Boot Setup (`backend/pom.xml`, `application.yml`, `application-test.yml`)**
   - Java 21 compilation target, Spring Boot 3.3.4, Spring Web, Data JPA, Security, Validation, Actuator, PostgreSQL driver, H2 (test), JJWT 0.12.6, Lombok 1.18.48, SpringDoc OpenAPI 2.6.0.
   - Include Maven Wrapper (`mvnw`, `mvnw.cmd`) for zero-friction Windows builds.
2. **Core Infrastructure (`config`, `entity`, `exception`, `dto`, `repository`, `mapper`)**
   - `BaseAuditableEntity`, domain enums (`Role`, `AccountStatus`, `EmploymentType`, `WorkMode`, `JobStatus`, `ApplicationStatus`, `InterviewType`, `InterviewStatus`, `Recommendation`, `CompanyVerificationStatus`, `NotificationType`).
   - `ApiResponse`, `PagedResponse`, `ErrorResponse`, `GlobalExceptionHandler`.
3. **Authentication & Security (`security`)**
   - `User`, `RefreshToken`, `UserPrincipal`, `CustomUserDetailsService`, `JwtService`, `JwtAuthenticationFilter`, `SecurityConfig` (BCrypt strength 12, stateless JWT, CORS, OpenAPI permitAll).
   - `AuthService` & `AuthController`: register (Candidate / Recruiter + optional Company), login, refresh token rotation, logout, `/me`.
4. **Candidate & Recruiter/Company Modules (`candidate`, `company`, `recruiter`)**
   - Normalized candidate profile + skills, education, experience, projects, certifications.
   - Company profile creation, listing, updates, and Admin verification workflow.
   - Recruiter-company association and strict company-scope authorization guards.

## Phase 2: Jobs, Applications, Resumes & Interviews
5. **Job Management (`job`)**
   - `Job` entity with `job_required_skills`, database indexes, `JobSpecification` dynamic filtering (keyword, skill, location, experience range, employment type, work mode, status), pagination & sorting.
6. **Resume Management (`resume`)**
   - `StorageService` interface + `LocalStorageService` writing outside public web root with SHA-256 checksums, PDF/DOCX validation, 5 MB limit, resume replacement (`is_active` toggle), and authorized streaming download.
7. **Application Management (`application`)**
   - Transactional apply flow, duplicate prevention (`UNIQUE (job_id, candidate_id)` + service guard), deterministic state transition validator (`APPLIED -> UNDER_REVIEW -> SHORTLISTED -> INTERVIEW_SCHEDULED -> SELECTED / REJECTED / WITHDRAWN`), immutable `ApplicationStatusHistory`.
8. **Interview Management (`interview`)**
   - Scheduling, rescheduling, cancelling, interviewer assignment, meeting links, and structured `InterviewFeedback` scoring.

## Phase 3: Notifications, Analytics, Admin, Seed Data & AI Ports
9. **Notification & Email System (`notification`, `service/EmailService`)**
   - Spring `ApplicationEventPublisher` domain events -> `@TransactionalEventListener` + `@Async` in-app notification persistence + configurable SMTP/logging `EmailService`.
10. **Analytics & Admin Governance (`analytics`, `controller/AdminController`)**
    - Recruiter funnel & status distribution metrics; Admin platform-wide metrics; Admin user suspension and company verification endpoints.
11. **AI Extension Points (`ai`)**
    - Ports for Resume Parser, Resume-JD Matcher (with explainable matching/missing skills and evidence), RAG Assistant, Interview Question Generator, and JD Generator, plus ethical AI guardrails and `GET /api/v1/ai/capabilities`.
12. **Data Seeder (`config/DataSeeder`)**
    - Configurable dev/demo seeding (gated by property/env) for quick verification of Admin, Recruiter, Company, Jobs, and Candidate workflows.

## Phase 4: Comprehensive Automated Testing
13. **Unit, Security, Controller & Integration Tests**
    - Auth tests (register, duplicate email, invalid login, refresh/logout, unauthorized access).
    - Candidate & Application workflow tests (apply, duplicate prevention, invalid state transitions).
    - Recruiter company-isolation authorization tests.
    - Resume upload validation tests (invalid MIME/extension/size).
    - MockMvc controller + Spring Security tests.

## Phase 5: Enterprise React + TypeScript Frontend
14. **Design System & App Shell (`frontend/`)**
    - Vite + React + TypeScript + Tailwind CSS, Linear/Notion-inspired light enterprise aesthetic (crisp borders, Slate/Indigo accents, structured sidebar, toast notifications, confirmation modals, empty/loading states).
15. **All Required Pages Wired to Spring Boot APIs**
    - Public: Landing, About, Login, Register, Job Listings, Job Details.
    - Candidate: Dashboard, Profile (skills/edu/exp/projects/certs), Resume Management, Browse Jobs, Applied Jobs & Application Timeline Tracking, Interview Schedule, Notifications.
    - Recruiter: Dashboard, Company Profile, Job Management, Create/Edit Job, Applicants List, Candidate Details + Resume Download + Status Actions, Interview Management + Feedback, Recruitment Analytics (Recharts).
    - Admin: Dashboard, User Management, Company Management (Verify/Reject), Job Monitoring, Platform Analytics (Recharts).

## Phase 6: Final Documentation, Docker & End-to-End Verification
16. **Complete Remaining Docs & Docker Setup**
    - `README.md`, `IMPLEMENTATION_GUIDE.md`, `TECH_STACK.md`, `DEVELOPMENT_ROADMAP.md`, `INTERVIEW_QUESTIONS.md`, `FUTURE_GENAI_INTEGRATION.md`, `docker-compose.yml`, `.env.example`, Dockerfiles.
17. **Build & Verification**
    - Run `mvnw.cmd test` and `mvnw.cmd package`, initialize PostgreSQL `hireflow` database and verify backend startup + Swagger/Actuator/API health, run `npm run build` on frontend, and verify zero compile/test errors.
