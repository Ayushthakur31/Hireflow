# HireFlow — Project Structure

```text
Hireflow/
├── docker-compose.yml              # Multi-container Postgres 18, Spring Boot, and Nginx React stack
├── .env.example                    # Environment configuration template (no real secrets)
├── .gitignore                      # Excludes .env, target/, node_modules/, dist/, storage/
├── .dockerignore                   # Excludes local build artifacts from Docker context
├── README.md                       # Main project overview and quickstart
├── ARCHITECTURE.md                 # Modular monolith design & security architecture
├── DATABASE_DESIGN.md              # 19-table PostgreSQL schema, indexes, and constraints
├── ER_DIAGRAM.md                   # Visual Mermaid ER diagram
├── API_DOCUMENTATION.md            # Complete REST API specification
├── AI_FEATURES.md                  # AI extension architecture, guardrails, and fallback provenance
├── DOCKER_SETUP.md                 # Docker Compose usage and health verification
├── DEPLOYMENT_GUIDE.md             # Environment variables and production hardening checklist
├── TESTING_GUIDE.md                # Automated unit, integration, and security test guide
├── IMPLEMENTATION_PLAN.md          # Phased engineering execution plan
│
├── backend/
│   ├── Dockerfile                  # Multi-stage Maven -> JRE 21 non-root container
│   ├── pom.xml                     # Spring Boot 3.3.4, Java 21 target, PDFBox, Mockito 5.24
│   └── src/
│       ├── main/java/com/hireflow/
│       │   ├── HireflowApplication.java
│       │   ├── config/             # SecurityConfig, OpenApiConfig, StorageProperties, DataSeeder
│       │   ├── security/           # AuthController, AuthService, JwtService, JwtFilter, RefreshToken
│       │   ├── entity/             # BaseAuditableEntity, User, AdminAuditLog, domain enums
│       │   ├── repository/         # UserRepository, AdminAuditLogRepository
│       │   ├── dto/                # ApiResponse, PagedResponse, ErrorResponse, Admin DTOs
│       │   ├── exception/          # GlobalExceptionHandler & custom exceptions
│       │   ├── mapper/             # UserMapper
│       │   ├── controller/         # AdminController
│       │   ├── service/            # AdminService, EmailService
│       │   ├── candidate/          # Profile, Skill, Education, Experience, Project, Certification
│       │   ├── company/            # Company profile & verification workflow
│       │   ├── recruiter/          # Recruiter profile & company association
│       │   ├── job/                # Job posting, JobSkill, JobSpecification search/filters
│       │   ├── application/        # Applications, duplicate guard, state machine & audit history
│       │   ├── resume/             # Secure PDF/DOCX storage & download authorization
│       │   ├── interview/          # Scheduling, rescheduling, cancellation, evaluation feedback
│       │   ├── notification/       # In-app notifications & async transactional event listener
│       │   ├── analytics/          # Candidate, Recruiter, and Admin aggregation dashboards
│       │   └── ai/                 # Gemini/fallback provider, parser, matcher, ranker, generators
│       ├── main/resources/
│       │   └── application.yml
│       └── test/
│           ├── java/com/hireflow/  # 12 unit & MockMvc integration/security test classes (44 tests)
│           └── resources/application-test.yml
│
└── frontend/
    ├── Dockerfile                  # Multi-stage Node 22 build -> Nginx 1.27 SPA + API proxy
    ├── nginx.conf                  # SPA fallback, /api/ proxy, 10M max body size
    ├── package.json
    ├── vite.config.ts
    ├── tailwind.config.js
    └── src/
        ├── App.tsx                 # Public, Candidate, Recruiter, and Admin routes
        ├── components/             # Reusable UI kit & AiProvenanceBadge
        ├── contexts/               # AuthContext & ToastContext
        ├── hooks/                  # useAuth, useToast
        ├── layouts/                # PublicLayout & DashboardLayout
        ├── pages/                  # public/, candidate/, recruiter/, admin/, shared/
        ├── routes/                 # ProtectedRoute role guard
        ├── schemas/                # Zod validation schemas
        ├── services/api/           # Central Axios client + refresh interceptor & typed APIs
        ├── types/                  # Strict TypeScript interfaces matching backend DTOs
        └── utils/                  # API error parser & date/currency/enum formatters
```
