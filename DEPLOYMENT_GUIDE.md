# HireFlow — Deployment Guide

## 1. Environment Variables Reference

| Variable | Required | Default | Description |
|---|---|---|---|
| `POSTGRES_DB` | Yes (Docker) | `hireflow` | PostgreSQL database name |
| `POSTGRES_USER` | Yes (Docker) | `hireflow_user` | PostgreSQL username |
| `POSTGRES_PASSWORD` | Yes | — | PostgreSQL password (never commit) |
| `DB_URL` | Local | `jdbc:postgresql://localhost:5432/hireflow` | JDBC URL |
| `DB_USERNAME` | Local | `postgres` | Local DB username |
| `DB_PASSWORD` | Local | — | Local DB password |
| `JWT_SECRET` | Yes | — | HMAC-SHA256 signing key (min 32 bytes) |
| `JWT_ACCESS_EXPIRATION_MS` | No | `900000` (15m) | Access token TTL |
| `JWT_REFRESH_EXPIRATION_MS` | No | `604800000` (7d) | Refresh token TTL |
| `STORAGE_TYPE` | No | `local` | Resume storage backend (`local` or future `s3`) |
| `HIREFLOW_STORAGE_PATH` | No | `./storage/resumes` | Non-public disk path for resumes |
| `CORS_ALLOWED_ORIGINS` | No | `http://localhost:5173,http://localhost:3000` | Comma-separated allowed origins |
| `HIREFLOW_MAIL_ENABLED` | No | `false` | Enable SMTP email dispatch |
| `GEMINI_API_KEY` | No | `""` | Gemini API key (empty uses rule-based fallback) |
| `HIREFLOW_SEED_ENABLED` | No | `false` | Enables `DataSeeder` admin bootstrap |
| `HIREFLOW_SEED_PASSWORD` | If seed=true | `""` | Password for bootstrapped `admin@hireflow.local` |
| `VITE_API_BASE_URL` | Frontend | `http://localhost:8080/api/v1` | API base URL (`/api/v1` behind Nginx) |

---

## 2. Production Hardening Checklist

1. **Database Schema Management:** For production deployments, transition `JPA_DDL_AUTO` from `update` to `validate` paired with versioned Flyway/Liquibase migrations.
2. **TLS Termination:** Place a TLS-terminating reverse proxy (AWS ALB, Cloudflare, or Nginx with Let's Encrypt) in front of the Nginx/backend containers and restrict `CORS_ALLOWED_ORIGINS` to HTTPS origins.
3. **Secrets Management:** Inject `JWT_SECRET`, `DB_PASSWORD`, and `GEMINI_API_KEY` via AWS Secrets Manager, Azure Key Vault, or Kubernetes Secrets instead of `.env` files.
4. **Object Storage:** Implement an S3 adapter for `StorageService` when running horizontally scaled backend replicas so resume files are shared across nodes.
5. **Rate Limiting & Caching:** Enable Redis for distributed rate limiting on `/api/v1/auth/**` and caching of public `/api/v1/jobs/**` queries.
