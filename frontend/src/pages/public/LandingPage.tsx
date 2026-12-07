import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowRight, Briefcase, Building2, CheckCircle2, MapPin, ShieldCheck, Sparkles } from 'lucide-react';
import { jobsApi } from '../../services/api/jobsApi';
import { formatEnumLabel, formatSalaryRange } from '../../utils/format';
import type { Job } from '../../types';

export const LandingPage: React.FC = () => {
  const [recentJobs, setRecentJobs] = useState<Job[]>([]);

  useEffect(() => {
    jobsApi
      .listPublished(0, 3)
      .then((res) => setRecentJobs(res.content))
      .catch(() => setRecentJobs([]));
  }, []);

  return (
    <div>
      <section className="bg-white border-b border-slate-200">
        <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-16 sm:py-24">
          <div className="max-w-3xl">
            <span className="inline-flex items-center gap-2 rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-medium text-indigo-700">
              <Sparkles className="h-3.5 w-3.5" /> Enterprise ATS &amp; AI-Assisted Hiring
            </span>
            <h1 className="mt-5 text-4xl sm:text-5xl font-bold tracking-tight text-slate-900">
              Precision hiring workflows from application to offer.
            </h1>
            <p className="mt-4 text-lg text-slate-600 leading-relaxed">
              HireFlow unifies candidate profiles, company-scoped job pipelines, secure resume storage,
              structured interview evaluation, and transparent skill-matching in a clean enterprise platform.
            </p>
            <div className="mt-8 flex flex-wrap gap-3">
              <Link to="/jobs" className="btn-primary px-5 py-2.5">
                Explore Open Roles <ArrowRight className="h-4 w-4" />
              </Link>
              <Link to="/register" className="btn-secondary px-5 py-2.5">
                Create Account
              </Link>
            </div>
          </div>
        </div>
      </section>

      <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-14">
        <div className="grid gap-6 md:grid-cols-3">
          <div className="card p-6 space-y-2">
            <div className="h-10 w-10 rounded-lg bg-indigo-50 text-indigo-600 flex items-center justify-center">
              <Briefcase className="h-5 w-5" />
            </div>
            <h3 className="text-base font-semibold text-slate-900">Candidate Experience</h3>
            <p className="text-sm text-slate-600">
              Manage normalized skills, upload PDF/DOCX resumes, inspect AI match gaps, and track every status change.
            </p>
          </div>
          <div className="card p-6 space-y-2">
            <div className="h-10 w-10 rounded-lg bg-emerald-50 text-emerald-600 flex items-center justify-center">
              <Building2 className="h-5 w-5" />
            </div>
            <h3 className="text-base font-semibold text-slate-900">Recruiter Pipelines</h3>
            <p className="text-sm text-slate-600">
              Company-isolated job management, explainable applicant ranking, interview scheduling, and conversion analytics.
            </p>
          </div>
          <div className="card p-6 space-y-2">
            <div className="h-10 w-10 rounded-lg bg-slate-100 text-slate-700 flex items-center justify-center">
              <ShieldCheck className="h-5 w-5" />
            </div>
            <h3 className="text-base font-semibold text-slate-900">Enterprise Governance</h3>
            <p className="text-sm text-slate-600">
              JWT + rotating refresh tokens, audit-logged company verification, and human-in-the-loop AI guardrails.
            </p>
          </div>
        </div>
      </section>

      {recentJobs.length > 0 && (
        <section className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 pb-16">
          <div className="flex items-center justify-between mb-6">
            <h2 className="text-xl font-semibold text-slate-900">Latest Open Positions</h2>
            <Link to="/jobs" className="text-sm font-medium text-indigo-600 hover:text-indigo-700">
              View all jobs →
            </Link>
          </div>
          <div className="grid gap-4 md:grid-cols-3">
            {recentJobs.map((job) => (
              <Link key={job.id} to={`/jobs/${job.id}`} className="card p-5 hover:border-indigo-300 transition-colors">
                <div className="flex items-center justify-between gap-2">
                  <span className="text-xs font-medium text-slate-500 flex items-center gap-1">
                    {job.companyName}
                    {job.companyVerified && <CheckCircle2 className="h-3.5 w-3.5 text-emerald-600" />}
                  </span>
                  <span className="text-xs rounded-full bg-slate-100 px-2 py-0.5 text-slate-600">
                    {formatEnumLabel(job.workMode)}
                  </span>
                </div>
                <h3 className="mt-2 font-semibold text-slate-900">{job.title}</h3>
                <p className="mt-1 text-xs text-slate-500 flex items-center gap-1">
                  <MapPin className="h-3.5 w-3.5" /> {job.location} • {formatSalaryRange(job.salaryMin, job.salaryMax, job.salaryCurrency || 'USD')}
                </p>
                <div className="mt-3 flex flex-wrap gap-1.5">
                  {job.requiredSkills.slice(0, 3).map((skill) => (
                    <span key={skill} className="rounded-md bg-indigo-50 px-2 py-0.5 text-xs text-indigo-700">
                      {skill}
                    </span>
                  ))}
                </div>
              </Link>
            ))}
          </div>
        </section>
      )}
    </div>
  );
};
