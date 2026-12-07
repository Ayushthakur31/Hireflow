# HireFlow — Enterprise Recruitment & Applicant Tracking System

**HireFlow** is a full-stack, AI-ready Enterprise Applicant Tracking System (ATS) engineered with **Java 21**, **Spring Boot 3.3**, **PostgreSQL**, and **React + TypeScript + Tailwind CSS**.

---

## Core Features

### Role-Based Workspaces
- **Candidate:** Profile & portfolio builder (skills, education, experience, projects, certifications), PDF/DOCX resume upload & management, AI resume parsing preview, job search & filtering, resume-job match evaluation, duplicate-protected job applications, status timeline tracking, withdrawal, interview schedule, and real-time in-app notifications.
- **Recruiter:** Company profile & verification request management, team visibility, job creation/publishing/closing/archiving, AI job description draft generator, applicant screening, secure applicant resume download, explainable candidate ranking, interview scheduling/rescheduling/cancellation, evaluation feedback, AI interview question generator, and funnel conversion analytics.
- **Admin:** Platform governance dashboard, user search/filtering, account activation/suspension (self-deactivation prevented), company verification approval/rejection, job & application monitoring, platform analytics, and immutable `admin_audit_logs`.

### Security & Architecture
- Modular monolith layered architecture (`controller` → `service` → `repository` → PostgreSQL) with strict DTO boundaries.
- Stateless **HS256 JWT** access tokens + database-backed rotating **Refresh Tokens** + **BCrypt (strength 12)** password hashing.
- Path-traversal-hardened local resume storage outside web root (`StorageService` abstraction ready for AWS S3).
- Decoupled `@Async` + `@TransactionalEventListener(AFTER_COMMIT)` notification pipeline with optional SMTP mail.
- Decoupled `com.hireflow.ai` extension layer supporting Gemini LLM via `GEMINI_API_KEY` and honest rule-based fallbacks when no LLM key is configured.

---

## Technology Stack

| Layer | Technologies |
|---|---|
| **Backend** | Java 21, Spring Boot 3.3.4, Spring Web MVC, Spring Data JPA, Hibernate, Spring Security, JJWT 0.12.6, Bean Validation, Spring Boot Actuator, SpringDoc OpenAPI 2.6.0, Apache PDFBox 3.0.3, Lombok |
| **Database** | PostgreSQL 18 (H2 PostgreSQL-mode for isolated automated tests) |
| **Frontend** | React 18, TypeScript, Vite 6, Tailwind CSS 3, React Router, Axios, React Hook Form, Zod, Recharts, Lucide React |
| **Testing & Containers** | JUnit 5, Mockito 5.24, Spring Boot Test, MockMvc, Spring Security Test, Awaitility, Docker, Docker Compose, Nginx |

---

## Prerequisites (Local Windows Setup)

- **Java JDK 21+** (verified on JDK 25 with Java 21 compilation target)
- **Maven 3.9+** (or IntelliJ IDEA bundled Maven / `.m2/wrapper`)
- **Node.js 20+** and **npm 10+**
- **PostgreSQL 16/18** (or Docker Desktop for containerized setup)

---

## Environment Configuration

Copy the template and set your own secrets (never commit `.env`):

```powershell
Copy-Item .env.example .env
```

Key required variables for running the backend locally:
- `DB_URL` (default: `jdbc:postgresql://localhost:5432/hireflow`)
- `DB_USERNAME` (default: `postgres`)
- `DB_PASSWORD` (your local PostgreSQL password)
- `JWT_SECRET` (random secret string, minimum 32 bytes/characters)
- Optional: `GEMINI_API_KEY` (leave blank to use deterministic rule-based AI fallbacks)
- Optional: `HIREFLOW_SEED_ENABLED=true` and `HIREFLOW_SEED_PASSWORD=<strong-password>` to bootstrap `admin@hireflow.local`

---

## Local Development Setup (Windows PowerShell)

### 1. Create PostgreSQL Database
```sql
CREATE DATABASE hireflow;
```

### 2. Run Spring Boot Backend
```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/hireflow"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="<your-postgres-password>"
$env:JWT_SECRET="<your-32-char-or-longer-jwt-secret>"
mvn -f backend/pom.xml spring-boot:run
```
Backend listens on `http://localhost:8080`.

### 3. Run React Frontend
```powershell
cd frontend
npm install
npm run dev
```
Frontend runs on `http://localhost:5173` (with Vite `/api` proxy or `VITE_API_BASE_URL=http://localhost:8080/api/v1`).

---

## Docker Setup

```powershell
Copy-Item .env.example .env
# Edit .env with strong POSTGRES_PASSWORD and JWT_SECRET
docker compose build
docker compose up -d
```
- Frontend (Nginx): `http://localhost:3000`
- Backend API (direct): `http://localhost:8080`
- PostgreSQL: internal to `hireflow-net` (not publicly exposed)

See [DOCKER_SETUP.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/DOCKER_SETUP.md) for container commands and troubleshooting.

---

## API & Technical Documentation

- Swagger UI (when backend is running): `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`
- [ARCHITECTURE.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/ARCHITECTURE.md)
- [DATABASE_DESIGN.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/DATABASE_DESIGN.md)
- [ER_DIAGRAM.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/ER_DIAGRAM.md)
- [API_DOCUMENTATION.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/API_DOCUMENTATION.md)
- [AI_FEATURES.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/AI_FEATURES.md)
- [TESTING_GUIDE.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/TESTING_GUIDE.md)
- [DEPLOYMENT_GUIDE.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/DEPLOYMENT_GUIDE.md)
- [PROJECT_STRUCTURE.md](file:///c:/Users/ayush/OneDrive/Desktop/Hireflow/PROJECT_STRUCTURE.md)

---

## Testing Commands

```powershell
# Backend unit + integration tests (44 tests across 12 suites)
mvn -f backend/pom.xml test

# Frontend TypeScript check & production build
npm --prefix frontend run typecheck
npm --prefix frontend run build
```
