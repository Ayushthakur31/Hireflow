# HireFlow — Docker Setup Guide

## Architecture Overview

`docker-compose.yml` orchestrates three isolated services over a dedicated bridge network (`hireflow-net`):

1. **`postgres` (`postgres:18-alpine`)**
   - Persists database state in named volume `hireflow_pgdata` (`/var/lib/postgresql`).
   - Not bound to any host public port (`0.0.0.0`) to prevent public database exposure.
   - Health check: `pg_isready`.
2. **`backend` (`backend/Dockerfile`)**
   - Multi-stage Maven + Eclipse Temurin 21 JRE Alpine image.
   - Runs as non-root user `hireflow`.
   - Persists uploaded PDF/DOCX resumes in named volume `hireflow_resumes` (`/app/storage/resumes`).
   - Health check: `/actuator/health` (`status: UP`).
3. **`frontend` (`frontend/Dockerfile` + `frontend/nginx.conf`)**
   - Multi-stage Node 22 build served by Nginx 1.27 Alpine on port `3000:80`.
   - Nginx serves the React SPA (`try_files $uri $uri/ /index.html`), proxies `/api/` to `http://backend:8080/api/`, and sets `client_max_body_size 10M` for 5MB resume uploads.

---

## Quick Start

1. **Create `.env` from `.env.example`:**
   ```powershell
   Copy-Item .env.example .env
   ```
   Edit `.env` and set strong values for:
   - `POSTGRES_PASSWORD`
   - `JWT_SECRET` (at least 32 characters)
   - Optionally `GEMINI_API_KEY`, `HIREFLOW_SEED_ENABLED=true`, and `HIREFLOW_SEED_PASSWORD`

2. **Validate Compose Configuration:**
   ```powershell
   docker compose --env-file .env.example config
   ```

3. **Build and Start Containers:**
   ```powershell
   docker compose build
   docker compose up -d
   ```

4. **Check Container Health & Logs:**
   ```powershell
   docker compose ps
   docker compose logs -f backend
   ```

5. **Stop Containers:**
   ```powershell
   docker compose down        # preserves volumes
   docker compose down -v     # removes volumes (destructive)
   ```
