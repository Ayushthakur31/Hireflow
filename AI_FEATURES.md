# HireFlow — AI Extension Architecture & Features

## 1. Design Philosophy & Ethical Guardrails

The `com.hireflow.ai` module is intentionally decoupled from core recruitment persistence and business logic:
- **Decision-Support Only:** Every matching score, ranking, and generated draft carries `advisoryOnly = true` and explicit disclaimers. AI never automatically rejects or selects candidates.
- **No Protected Attributes:** Matching and candidate ranking operate strictly on normalized job/candidate skills (`skills.normalized_name`) and relevant experience years—never inferring or weighting religion, gender, ethnicity, age, or disability.
- **Honest Provenance:** Every response explicitly sets `aiGenerated` (`true` vs `false`) and `provider` (`GEMINI` vs `RULE_BASED_FALLBACK` / `RULE_BASED_TEMPLATE`), never disguising deterministic fallback outputs as LLM-generated content.
- **Privacy & Secret Hygiene:** External LLM credentials are read exclusively from the `GEMINI_API_KEY` environment variable. Sensitive resume content is never logged.

---

## 2. Provider Abstraction (`AiTextGeneratorProvider`)

- **Interface:** `com.hireflow.ai.provider.AiTextGeneratorProvider`
- **Current Adapter:** `GeminiAiProvider` (Spring `RestClient` with configurable connect/read timeouts, HTTP `429` rate-limit protection, and graceful fallback).
- **Future Spring AI Integration:** Swap or add a Spring AI `ChatClient` + `pgvector` RAG adapter implementing `AiTextGeneratorProvider` without altering controllers, matching rules, or core ATS modules.

---

## 3. Implemented Capabilities (`/api/v1/ai`)

1. **Resume Parsing (`POST /api/v1/ai/resumes/{resumeId}/parse`, `POST /api/v1/ai/resumes/parse-upload`)**
   - Supports PDF (Apache PDFBox 3.0.3) and DOCX (`ZipInputStream` + XXE-hardened XML parser).
   - Extracts `name`, `email`, `phone`, `skills`, `education`, `experience`, `projects`, and `certifications`.
   - Returns `reviewRequired = true` and never overwrites candidate profiles automatically.
2. **Resume-Job Matching (`POST /api/v1/ai/match`)**
   - Evaluates weighted overlap (75% required/preferred skill match + 25% experience alignment).
   - Returns `overallMatchScore`, `matchingSkills`, `missingSkills`, `matchExplanation`, and `improvementSuggestions`.
3. **Explainable Candidate Ranking (`GET /api/v1/ai/jobs/{jobId}/rank-candidates`)**
   - Company-scoped to authorized recruiters or admins for a specific job.
   - Ranks applicants transparently by skill/experience score with full matching/missing skill evidence.
4. **Job Description Generator (`POST /api/v1/ai/jobs/generate-description`)**
   - Generates structured `overview`, `responsibilities`, `requiredQualifications`, `preferredQualifications`, and `skills` (`editableBeforePublish = true`).
5. **Interview Question Generator (`POST /api/v1/ai/interviews/generate-questions`)**
   - Generates `technicalQuestions`, `behavioralQuestions`, `problemSolvingQuestions`, and `situationalQuestions` grounded in job requirements and candidate skills.
