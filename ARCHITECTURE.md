# HireFlow — Software Architecture Document

## 1. Executive Overview

**HireFlow** is an enterprise recruitment and Applicant Tracking System (ATS) engineered with **Java 21**, **Spring Boot 3.3**, **PostgreSQL**, and **React + TypeScript**. It supports the end-to-end hiring lifecycle across three distinct role boundaries (`ADMIN`, `RECRUITER`, `CANDIDATE`) while maintaining strict security, transactional integrity, and clean modular boundaries.

The system is built as a **Modular Monolith** using a Clean Layered Architecture. Each business capability resides in a dedicated domain module with explicit service interfaces, DTO contracts, and domain exceptions, allowing individual modules (e.g., `notification`, `resume`, `analytics`, `ai`) to be extracted into standalone microservices or wired to Apache Kafka / Redis without rewriting core business logic.

---

## 2. Architectural Style & Design Principles

### 2.1 Modular Monolith Architecture
- **Why Modular Monolith first?** Eliminates premature distributed-system complexity (network latency, distributed transactions, service discovery) while enforcing strict internal module boundaries through package encapsulation, DTO boundaries, and Spring application events.
- **Microservice Readiness:** Cross-module interactions go through service interfaces or Spring `ApplicationEventPublisher` domain events (e.g., `NotificationEvent`), making future extraction to Spring Cloud Gateway + Kafka + dedicated services straightforward.

### 2.2 Core Engineering Principles
- **Separation of Concerns:** Controllers handle HTTP serialization, validation, and status codes; Services contain all business logic and `@Transactional` boundaries; Repositories handle persistence.
- **No Entity Leakage:** JPA entities never cross controller boundaries. Every endpoint accepts and returns immutable/validated DTOs.
- **Constructor-Based Dependency Injection:** All Spring beans use constructor injection (`@RequiredArgsConstructor` or explicit constructors) for testability and immutability.
- **SOLID & DRY:**
  - *Single Responsibility:* Separate `StorageService`, `EmailService`, `JwtService`, `ApplicationStatusTransitionValidator`.
  - *Open/Closed & Dependency Inversion:* `StorageService` abstracts local filesystem storage from future AWS S3; `EmailService` abstracts SMTP/console mail; `com.hireflow.ai` exposes Port interfaces (`ResumeParserPort`, `ResumeJobMatcherPort`, etc.) implemented by replaceable adapters.
- **Centralized Exception Handling:** `@RestControllerAdvice` (`GlobalExceptionHandler`) maps domain, validation, security, and storage exceptions into a uniform `ErrorResponse` payload with correlation timestamps and field-level error maps.

---

## 3. High-Level System Architecture

```mermaid
flowchart TB
    Client["React + Vite + TypeScript SPA<br/>(Public | Candidate | Recruiter | Admin)"]
    Gateway["Spring Web MVC + Security Filter Chain<br/>(CORS | JwtAuthenticationFilter | RBAC)"]

    subgraph Monolith["HireFlow Spring Boot Modular Monolith (com.hireflow)"]
        Auth["security<br/>AuthController, AuthService, JwtService"]
        Cand["candidate<br/>Profile, Skills, Edu, Exp, Projects, Certs"]
        Rec["recruiter & company<br/>Company Verification & Recruiter Scope"]
        Job["job<br/>Job CRUD, Search, Specification Filters"]
        App["application<br/>Apply, Duplicate Guard, State Machine, History"]
        Res["resume<br/>Upload/Download, Validation, StorageService"]
        Int["interview<br/>Scheduling, Rescheduling, Feedback"]
        Notif["notification<br/>In-App Alerts, Async Events, EmailService"]
        Analyt["analytics<br/>Recruiter & Admin Aggregation Metrics"]
        Admin["controller/service (Admin)<br/>User & Platform Governance"]
        AI["ai (Extension Ports)<br/>ResumeParserPort, MatcherPort, RAGPort"]
    end

    PG[("PostgreSQL 18<br/>Relational Core + Indexes")]
    FS[("Local Secure Storage<br/>(Outside Web Root)<br/>Future: AWS S3")]
    ExtFuture["Future Extensions:<br/>Redis Cache | Kafka | Spring AI + Gemini + pgvector"]

    Client -->|"HTTPS / REST JSON + Bearer JWT"| Gateway
    Gateway --> Auth
    Gateway --> Cand
    Gateway --> Rec
    Gateway --> Job
    Gateway --> App
    Gateway --> Res
    Gateway --> Int
    Gateway --> Notif
    Gateway --> Analyt
    Gateway --> Admin

    App -->|"Domain Events"| Notif
    Int -->|"Domain Events"| Notif
    Res -->|"StoragePort"| FS
    Monolith -->|"Spring Data JPA / Hibernate"| PG
    AI -.->|"Future Adapter Wiring"| ExtFuture
```

---

## 4. Backend Package Structure

```text
com.hireflow
├── HireflowApplication.java
├── config/                 # SecurityConfig, OpenApiConfig, StorageProperties, DataSeeder (env-gated)
├── security/               # JwtService, JwtAuthenticationFilter, UserPrincipal, AuthController, AuthService, RefreshToken
├── entity/                 # BaseAuditableEntity, User, shared domain enums
├── repository/             # UserRepository
├── dto/                    # ApiResponse, PagedResponse, ErrorResponse, Auth DTOs
├── exception/              # GlobalExceptionHandler & custom typed exceptions
├── mapper/                 # Shared UserMapper
├── controller/             # AdminController (user/company/job platform administration)
├── service/                # AdminService, EmailService (interface + ConfigurableEmailService)
├── candidate/              # entity, repository, dto, mapper, service, controller
├── company/                # entity, repository, dto, mapper, service, controller
├── recruiter/              # entity, repository, dto, mapper, service, controller
├── job/                    # entity, repository, specification, dto, mapper, service, controller
├── application/            # entity, repository, state-machine validator, dto, mapper, service, controller
├── resume/                 # entity, repository, storage (StorageService, LocalStorageService), dto, service, controller
├── interview/              # entity, repository, dto, mapper, service, controller
├── notification/           # entity, repository, event listener, dto, service, controller
├── analytics/              # dto, service, controller
└── ai/                     # config, provider (GeminiAiProvider), parser, matching, generator, dto, controller
```

---

## 5. Security & Authorization Architecture

1. **Stateless JWT + Stateful Refresh Token:**
   - Access tokens are short-lived HS256 JWTs signed with an environment-configured secret (`JWT_SECRET`) containing `sub` (email), `userId`, and `role`.
   - Refresh tokens are cryptographically random UUID tokens persisted in `refresh_tokens` with expiry timestamps and `revoked` flags, enabling token rotation and true logout invalidation.
2. **Password Hashing:** BCrypt (`BCryptPasswordEncoder` with strength 12) for all user passwords; plain-text passwords are never logged or persisted.
3. **Method & Resource-Level Authorization:**
   - Route-level RBAC via Spring Security `SecurityFilterChain` + `@PreAuthorize` annotations.
   - Ownership enforcement inside services:
     - Candidates can only view/edit their own profile, resumes, applications, and interviews.
     - Recruiters can only manage jobs, view applicants, download resumes of applicants, and schedule interviews for jobs belonging to their authorized `company_id`.
     - Admins have platform-wide governance (user status management, company verification, job oversight, platform analytics).
4. **Secure File Serving:** Resumes are stored outside the static web root (`./storage/resumes` configurable via `HIREFLOW_STORAGE_PATH`) using UUID-prefixed storage keys and downloaded only via authenticated streaming endpoints (`GET /api/v1/resumes/{id}`) after ownership/recruiter-applicant authorization checks.

---

## 6. Transactional & Event-Driven Boundaries

- **Application Submission (`@Transactional`):** Checks job open status & deadline -> checks duplicate `(job_id, candidate_id)` -> verifies resume ownership -> persists `Application` + initial `ApplicationStatusHistory` -> publishes `NotificationDomainEvent`.
- **Application Status Transition (`@Transactional`):** Enforces deterministic state machine transitions (e.g., `WITHDRAWN` and `SELECTED` cannot transition arbitrarily; candidates can only transition to `WITHDRAWN`) -> records immutable `ApplicationStatusHistory` with `changed_by_user_id` -> publishes notification event.
- **Event Decoupling (`@TransactionalEventListener` + `@Async`):** Notifications are triggered via Spring `ApplicationEventPublisher` after transaction commit so email/notification dispatch never causes unnecessary rollbacks of core recruitment writes, and can be swapped to a Kafka producer with zero changes to `ApplicationService` or `InterviewService`.

---

## 7. Future Integration Readiness

- **Redis:** Drop-in `@Cacheable` layer for public job searches (`jobs`), company profiles, and analytics summaries, plus distributed rate limiting.
- **Apache Kafka:** Replace in-process `ApplicationEventPublisher` listeners in `com.hireflow.notification` with Kafka topic producers/consumers (`hireflow.application.events`, `hireflow.interview.events`).
- **AWS S3:** Implement `S3StorageService implements StorageService` gated by `@ConditionalOnProperty(name = "hireflow.storage.type", havingValue = "s3")`.
- **GenAI / RAG (`com.hireflow.ai`):** Spring AI + Gemini LLM + `pgvector` adapters implement `ResumeParserPort`, `ResumeJobMatcherPort`, `RagRecruitmentAssistantPort`, `InterviewQuestionGeneratorPort`, and `JobDescriptionGeneratorPort` strictly as human-in-the-loop decision support.
