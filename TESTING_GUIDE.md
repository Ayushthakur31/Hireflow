# HireFlow — Testing Guide

## 1. Automated Backend Tests

All automated tests run against an isolated in-memory **H2 database in `MODE=PostgreSQL`** (`backend/src/test/resources/application-test.yml`) so they never touch production or local PostgreSQL data.

### Running the Full Backend Suite
```powershell
mvn -f backend/pom.xml test
```
*(In offline/air-gapped environments after initial dependency resolution, use `mvn -f backend/pom.xml -o test`.)*

### Test Coverage Breakdown (44 Tests Across 12 Classes)

#### Unit Tests (41 Tests — JUnit 5 & Mockito)
- `AuthServiceTest` (5): candidate registration, admin self-registration rejection, duplicate email conflict, suspended account login rejection, expired refresh token rejection.
- `CandidateServiceTest` (4): profile update, normalized skill catalog reuse, invalid education year range, invalid experience date range.
- `CompanyAndRecruiterServiceTest` (4): company creation + recruiter auto-link, duplicate company conflict, cross-company edit rejection, company association.
- `JobServiceTest` (4): job creation + normalized skills, invalid salary range rejection, archived job state guard, unauthorized recruiter guard.
- `ApplicationServiceAndValidatorTest` (5): job application + history + events, duplicate application prevention, closed job guard, status transition recording, deterministic state validator rules.
- `ResumeServiceTest` (4): valid PDF upload + primary flag, spoofed PDF magic-byte rejection, unsupported extension rejection, unauthorized non-applicant recruiter download guard.
- `InterviewServiceTest` (3): interview scheduling + auto-transition to `INTERVIEW_SCHEDULED`, online meeting link requirement, completed interview cancellation guard.
- `NotificationServiceTest` (3): event deduplication window, owner mark-as-read, cross-user delete rejection.
- `AdminAndAnalyticsServiceTest` (4): self-deactivation guard, user suspension + token revocation + audit log, company verification + recruiter notification, candidate analytics aggregation.
- `AiServicesTest` (5): DOCX extraction without mutating profile, malformed PDF graceful error, deterministic skill-experience matching, JD template fallback, interview question template fallback.

#### Integration & Security Tests (3 Tests — `@SpringBootTest` + `MockMvc`)
- `AuthAndSecurityIntegrationTest` (2): full register/login/refresh-rotation/logout cycle, duplicate `409`, invalid login `401`, unauthenticated `401`, filter-level `403` RBAC on Candidate/Recruiter/Admin routes.
- `RecruitmentWorkflowIntegrationTest` (1): full end-to-end hiring lifecycle across Admin verification, Recruiter company isolation, Candidate skills/PDF upload, duplicate apply `409`, `internalNotes` masking, interview scheduling/feedback, async notification delivery (`Awaitility`), analytics aggregation, and AI endpoints.

---

## 2. Frontend Verification

```powershell
npm --prefix frontend run typecheck
npm --prefix frontend run build
```

---

## 3. Java 25 Compatibility Note
`backend/pom.xml` pins `mockito.version=5.24.0` and `byte-buddy.version=1.18.17` with `maven-surefire-plugin` `-javaagent` configuration so Mockito inline mocks execute cleanly on Java 21 through Java 25 without dynamic self-attach pipe errors.
