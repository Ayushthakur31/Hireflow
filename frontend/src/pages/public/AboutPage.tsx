import React from 'react';
import { Shield, Cpu, Database, Layers } from 'lucide-react';

export const AboutPage: React.FC = () => (
  <div className="mx-auto max-w-4xl px-4 sm:px-6 lg:px-8 py-12 space-y-8">
    <div>
      <h1 className="text-3xl font-bold text-slate-900">About HireFlow</h1>
      <p className="mt-3 text-slate-600 leading-relaxed">
        HireFlow is built as a modular-monolith Java 21 + Spring Boot 3.3 backend paired with a PostgreSQL
        relational schema and a TypeScript + React SaaS frontend.
      </p>
    </div>

    <div className="grid gap-5 sm:grid-cols-2">
      <div className="card p-6 space-y-2">
        <Layers className="h-5 w-5 text-indigo-600" />
        <h2 className="font-semibold text-slate-900">Clean Modular Boundaries</h2>
        <p className="text-sm text-slate-600">
          Candidate, Company, Recruiter, Job, Application, Resume, Interview, Notification, Analytics, Admin, and AI modules interact through DTOs and Spring domain events.
        </p>
      </div>
      <div className="card p-6 space-y-2">
        <Shield className="h-5 w-5 text-emerald-600" />
        <h2 className="font-semibold text-slate-900">Defense-in-Depth Security</h2>
        <p className="text-sm text-slate-600">
          Stateless HS256 JWT access tokens, rotating database-backed refresh tokens, BCrypt-12 password hashing, and strict company-ownership authorization.
        </p>
      </div>
      <div className="card p-6 space-y-2">
        <Database className="h-5 w-5 text-sky-600" />
        <h2 className="font-semibold text-slate-900">PostgreSQL Audit Integrity</h2>
        <p className="text-sm text-slate-600">
          Normalized skill catalogs, duplicate-application constraints, immutable application status history, and admin audit logs.
        </p>
      </div>
      <div className="card p-6 space-y-2">
        <Cpu className="h-5 w-5 text-violet-600" />
        <h2 className="font-semibold text-slate-900">Responsible AI Extension</h2>
        <p className="text-sm text-slate-600">
          Supports Gemini LLM or transparent rule-based fallbacks strictly as human-in-the-loop decision support—never auto-rejecting candidates or using protected attributes.
        </p>
      </div>
    </div>
  </div>
);
