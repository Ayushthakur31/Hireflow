import React, { useCallback, useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { Briefcase, CheckCircle2, MapPin, Search, SlidersHorizontal } from 'lucide-react';
import { jobsApi, type JobSearchParams } from '../../services/api/jobsApi';
import { EmptyState, ErrorState, LoadingState, Pagination } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDate, formatEnumLabel, formatSalaryRange } from '../../utils/format';
import type { EmploymentType, Job, PagedResponse, WorkMode } from '../../types';

export const JobListPage: React.FC = () => {
  const location = useLocation();
  const inCandidateWorkspace = location.pathname.startsWith('/candidate');
  const detailPrefix = inCandidateWorkspace ? '/candidate/jobs' : '/jobs';

  const [keyword, setKeyword] = useState('');
  const [skillInput, setSkillInput] = useState('');
  const [locFilter, setLocFilter] = useState('');
  const [employmentType, setEmploymentType] = useState<EmploymentType | ''>('');
  const [workMode, setWorkMode] = useState<WorkMode | ''>('');
  const [maxExp, setMaxExp] = useState<string>('');
  const [page, setPage] = useState(0);

  const [data, setData] = useState<PagedResponse<Job> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadJobs = useCallback(async (targetPage = page) => {
    setLoading(true);
    setError(null);
    try {
      const skills = skillInput
        .split(',')
        .map((s) => s.trim())
        .filter(Boolean);
      const params: JobSearchParams = {
        keyword: keyword.trim() || undefined,
        skills: skills.length > 0 ? skills : undefined,
        location: locFilter.trim() || undefined,
        employmentType,
        workMode,
        maxExperience: maxExp !== '' ? Number(maxExp) : undefined,
        page: targetPage,
        size: 10,
      };
      const result = await jobsApi.search(params);
      setData(result);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [keyword, skillInput, locFilter, employmentType, workMode, maxExp, page]);

  useEffect(() => {
    void loadJobs(page);
  }, [page, loadJobs]);

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    setPage(0);
    void loadJobs(0);
  };

  const resetFilters = () => {
    setKeyword('');
    setSkillInput('');
    setLocFilter('');
    setEmploymentType('');
    setWorkMode('');
    setMaxExp('');
    setPage(0);
  };

  return (
    <div className={inCandidateWorkspace ? 'space-y-6' : 'mx-auto max-w-7xl px-4 sm:px-6 lg:px-8 py-10 space-y-6'}>
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Open Job Opportunities</h1>
          <p className="text-sm text-slate-500">
            Search published roles by title, skills, location, work mode, and experience
          </p>
        </div>
        {data && (
          <span className="text-xs font-medium text-slate-500">
            {data.totalElements} {data.totalElements === 1 ? 'role' : 'roles'} found
          </span>
        )}
      </div>

      <form onSubmit={handleSearch} className="card p-5 space-y-4">
        <div className="grid gap-3 md:grid-cols-4">
          <div className="relative md:col-span-2">
            <Search className="h-4 w-4 text-slate-400 absolute left-3 top-2.5" />
            <input
              className="input-field pl-9"
              placeholder="Role title, keyword, or company..."
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
            />
          </div>
          <input
            className="input-field"
            placeholder="Skills (e.g. Java, React)"
            value={skillInput}
            onChange={(e) => setSkillInput(e.target.value)}
          />
          <input
            className="input-field"
            placeholder="Location (e.g. Bengaluru)"
            value={locFilter}
            onChange={(e) => setLocFilter(e.target.value)}
          />
        </div>

        <div className="grid gap-3 sm:grid-cols-4 items-center">
          <select
            className="input-field"
            value={employmentType}
            onChange={(e) => setEmploymentType(e.target.value as EmploymentType | '')}
          >
            <option value="">All Employment Types</option>
            <option value="FULL_TIME">Full Time</option>
            <option value="PART_TIME">Part Time</option>
            <option value="CONTRACT">Contract</option>
            <option value="INTERNSHIP">Internship</option>
          </select>

          <select
            className="input-field"
            value={workMode}
            onChange={(e) => setWorkMode(e.target.value as WorkMode | '')}
          >
            <option value="">All Work Modes</option>
            <option value="ONSITE">Onsite</option>
            <option value="REMOTE">Remote</option>
            <option value="HYBRID">Hybrid</option>
          </select>

          <input
            type="number"
            min={0}
            max={40}
            className="input-field"
            placeholder="Your experience (max yrs)"
            value={maxExp}
            onChange={(e) => setMaxExp(e.target.value)}
          />

          <div className="flex gap-2">
            <button type="submit" className="btn-primary flex-1">
              <SlidersHorizontal className="h-4 w-4" /> Apply Filters
            </button>
            <button type="button" onClick={resetFilters} className="btn-secondary">
              Reset
            </button>
          </div>
        </div>
      </form>

      {loading && <LoadingState message="Searching open jobs..." />}
      {!loading && error && <ErrorState message={error} onRetry={() => void loadJobs(page)} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState
          title="No matching roles found"
          description="Try broadening your skill tags, location, or experience filters."
          action={
            <button type="button" onClick={resetFilters} className="btn-secondary">
              Clear all filters
            </button>
          }
        />
      )}

      {!loading && !error && data && data.content.length > 0 && (
        <div className="space-y-3">
          {data.content.map((job) => (
            <Link
              key={job.id}
              to={`${detailPrefix}/${job.id}`}
              className="card p-5 block hover:border-indigo-300 transition-colors"
            >
              <div className="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                <div className="space-y-1.5">
                  <div className="flex items-center gap-2 text-xs font-medium text-slate-500">
                    <span>{job.companyName}</span>
                    {job.companyVerified && (
                      <span className="inline-flex items-center gap-1 text-emerald-700">
                        <CheckCircle2 className="h-3.5 w-3.5" /> Verified
                      </span>
                    )}
                    <span>•</span>
                    <span>Posted {formatDate(job.createdAt)}</span>
                  </div>
                  <h2 className="text-lg font-semibold text-slate-900">{job.title}</h2>
                  <div className="flex flex-wrap items-center gap-3 text-xs text-slate-600">
                    <span className="inline-flex items-center gap-1">
                      <MapPin className="h-3.5 w-3.5" /> {job.location}
                    </span>
                    <span className="inline-flex items-center gap-1">
                      <Briefcase className="h-3.5 w-3.5" /> {formatEnumLabel(job.employmentType)} •{' '}
                      {formatEnumLabel(job.workMode)}
                    </span>
                    <span>
                      {job.minExperienceYears}
                      {job.maxExperienceYears ? `–${job.maxExperienceYears}` : '+'} yrs exp
                    </span>
                    <span>
                      {formatSalaryRange(job.salaryMin, job.salaryMax, job.salaryCurrency || 'USD')}
                    </span>
                  </div>
                </div>
                <span className="btn-secondary shrink-0 text-xs">View Details →</span>
              </div>
              {job.requiredSkills.length > 0 && (
                <div className="mt-3 flex flex-wrap gap-1.5">
                  {job.requiredSkills.map((skill) => (
                    <span
                      key={skill}
                      className="rounded-md bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700"
                    >
                      {skill}
                    </span>
                  ))}
                </div>
              )}
            </Link>
          ))}
          <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
        </div>
      )}
    </div>
  );
};
