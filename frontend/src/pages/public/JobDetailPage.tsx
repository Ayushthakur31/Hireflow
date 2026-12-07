import React, { useEffect, useState } from 'react';
import { Link, useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Calendar, CheckCircle2, MapPin, Send, Sparkles } from 'lucide-react';
import { jobsApi } from '../../services/api/jobsApi';
import { applicationsApi } from '../../services/api/applicationsApi';
import { resumesApi } from '../../services/api/resumesApi';
import { aiApi } from '../../services/api/analyticsAdminAiApi';
import { useAuth, useToast } from '../../hooks';
import { ErrorState, LoadingState, StatusBadge } from '../../components/ui';
import { AiProvenanceBadge } from '../../components/AiProvenanceBadge';
import { extractApiError } from '../../utils/errors';
import { formatDate, formatEnumLabel, formatSalaryRange } from '../../utils/format';
import type { Job, ResumeItem, ResumeMatchResult } from '../../types';

export const JobDetailPage: React.FC = () => {
  const { id } = useParams();
  const jobId = Number(id);
  const location = useLocation();
  const navigate = useNavigate();
  const { user, isAuthenticated } = useAuth();
  const { showToast } = useToast();

  const backPath = location.pathname.startsWith('/candidate') ? '/candidate/jobs' : '/jobs';

  const [job, setJob] = useState<Job | null>(null);
  const [resumes, setResumes] = useState<ResumeItem[]>([]);
  const [selectedResumeId, setSelectedResumeId] = useState<string>('');
  const [coverLetter, setCoverLetter] = useState('');
  const [applying, setApplying] = useState(false);

  const [matchResult, setMatchResult] = useState<ResumeMatchResult | null>(null);
  const [matchingLoading, setMatchingLoading] = useState(false);

  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const load = async () => {
      setLoading(true);
      setError(null);
      try {
        const fetchedJob = await jobsApi.getById(jobId);
        if (!active) return;
        setJob(fetchedJob);

        if (user?.role === 'CANDIDATE') {
          const myResumes = await resumesApi.getMyResumes();
          if (!active) return;
          setResumes(myResumes);
          const primary = myResumes.find((r) => r.active) ?? myResumes[0];
          if (primary) setSelectedResumeId(String(primary.id));
        }
      } catch (err) {
        if (active) setError(extractApiError(err).message);
      } finally {
        if (active) setLoading(false);
      }
    };
    void load();
    return () => {
      active = false;
    };
  }, [jobId, user?.role]);

  const handleApply = async (e: React.FormEvent) => {
    e.preventDefault();
    setApplying(true);
    try {
      await applicationsApi.apply({
        jobId,
        resumeId: selectedResumeId ? Number(selectedResumeId) : null,
        coverLetter: coverLetter.trim() || undefined,
      });
      showToast('Application submitted successfully!', 'success');
      navigate('/candidate/applications');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setApplying(false);
    }
  };

  const handleCheckMatch = async () => {
    setMatchingLoading(true);
    try {
      const result = await aiApi.matchResumeToJob({
        jobId,
        resumeId: selectedResumeId ? Number(selectedResumeId) : null,
      });
      setMatchResult(result);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setMatchingLoading(false);
    }
  };

  if (loading) return <LoadingState message="Loading job details..." />;
  if (error || !job) return <ErrorState message={error || 'Job not found'} />;

  return (
    <div className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8 py-8 space-y-6">
      <Link to={backPath} className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900">
        <ArrowLeft className="h-4 w-4" /> Back to Jobs
      </Link>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="lg:col-span-2 space-y-6">
          <div className="card p-6 space-y-4">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2 text-sm text-slate-600">
                <span className="font-medium text-slate-900">{job.companyName}</span>
                {job.companyVerified && (
                  <span className="inline-flex items-center gap-1 text-xs text-emerald-700">
                    <CheckCircle2 className="h-3.5 w-3.5" /> Verified
                  </span>
                )}
              </div>
              <StatusBadge value={job.status} />
            </div>

            <h1 className="text-2xl font-bold text-slate-900">{job.title}</h1>

            <div className="flex flex-wrap gap-4 text-sm text-slate-600">
              <span className="inline-flex items-center gap-1.5">
                <MapPin className="h-4 w-4 text-slate-400" /> {job.location}
              </span>
              <span>{formatEnumLabel(job.employmentType)}</span>
              <span>{formatEnumLabel(job.workMode)}</span>
              <span>
                {job.minExperienceYears}
                {job.maxExperienceYears ? `–${job.maxExperienceYears}` : '+'} yrs exp
              </span>
              <span>{formatSalaryRange(job.salaryMin, job.salaryMax, job.salaryCurrency || 'USD')}</span>
            </div>

            {job.applicationDeadline && (
              <p className="text-xs text-slate-500 inline-flex items-center gap-1.5">
                <Calendar className="h-3.5 w-3.5" /> Apply by {formatDate(job.applicationDeadline)} •{' '}
                {job.openingsCount} opening(s)
              </p>
            )}
          </div>

          <div className="card p-6 space-y-5">
            <div>
              <h2 className="text-base font-semibold text-slate-900 mb-2">Role Overview</h2>
              <p className="text-sm text-slate-700 whitespace-pre-line leading-relaxed">
                {job.description}
              </p>
            </div>
            {job.responsibilities && (
              <div>
                <h2 className="text-base font-semibold text-slate-900 mb-2">Responsibilities</h2>
                <p className="text-sm text-slate-700 whitespace-pre-line leading-relaxed">
                  {job.responsibilities}
                </p>
              </div>
            )}
            {job.qualifications && (
              <div>
                <h2 className="text-base font-semibold text-slate-900 mb-2">Qualifications</h2>
                <p className="text-sm text-slate-700 whitespace-pre-line leading-relaxed">
                  {job.qualifications}
                </p>
              </div>
            )}
            <div className="grid gap-4 sm:grid-cols-2 pt-2">
              <div>
                <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2">
                  Required Skills
                </h3>
                <div className="flex flex-wrap gap-1.5">
                  {job.requiredSkills.map((s) => (
                    <span key={s} className="rounded-md bg-indigo-50 px-2.5 py-1 text-xs font-medium text-indigo-700">
                      {s}
                    </span>
                  ))}
                </div>
              </div>
              {job.preferredSkills.length > 0 && (
                <div>
                  <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-500 mb-2">
                    Preferred Skills
                  </h3>
                  <div className="flex flex-wrap gap-1.5">
                    {job.preferredSkills.map((s) => (
                      <span key={s} className="rounded-md bg-slate-100 px-2.5 py-1 text-xs font-medium text-slate-700">
                        {s}
                      </span>
                    ))}
                  </div>
                </div>
              )}
            </div>
          </div>
        </div>

        <div className="space-y-4">
          {!isAuthenticated && (
            <div className="card p-6 space-y-3">
              <h2 className="text-base font-semibold text-slate-900">Ready to apply?</h2>
              <p className="text-sm text-slate-600">
                Sign in or create a candidate account to submit your application and check your skill match.
              </p>
              <Link to="/login" className="btn-primary w-full">
                Sign in to Apply
              </Link>
            </div>
          )}

          {user?.role === 'CANDIDATE' && (
            <>
              <form onSubmit={handleApply} className="card p-6 space-y-4">
                <h2 className="text-base font-semibold text-slate-900">Submit Application</h2>

                <div>
                  <label className="block text-xs font-medium text-slate-600 mb-1">
                    Select Resume
                  </label>
                  <select
                    className="input-field"
                    value={selectedResumeId}
                    onChange={(e) => setSelectedResumeId(e.target.value)}
                  >
                    <option value="">Use profile without attachment</option>
                    {resumes.map((r) => (
                      <option key={r.id} value={r.id}>
                        {r.originalFilename} {r.active ? '(Primary)' : ''}
                      </option>
                    ))}
                  </select>
                  {resumes.length === 0 && (
                    <Link to="/candidate/resumes" className="mt-1 inline-block text-xs text-indigo-600 hover:underline">
                      Upload a PDF/DOCX resume →
                    </Link>
                  )}
                </div>

                <div>
                  <label className="block text-xs font-medium text-slate-600 mb-1">
                    Cover Letter (optional)
                  </label>
                  <textarea
                    rows={4}
                    className="input-field"
                    placeholder="Highlight your relevant experience and motivation..."
                    value={coverLetter}
                    onChange={(e) => setCoverLetter(e.target.value)}
                  />
                </div>

                <button
                  type="submit"
                  disabled={applying || job.status !== 'OPEN'}
                  className="btn-primary w-full"
                >
                  <Send className="h-4 w-4" />
                  {applying ? 'Submitting...' : job.status === 'OPEN' ? 'Apply Now' : 'Applications Closed'}
                </button>
              </form>

              <div className="card p-6 space-y-4">
                <div className="flex items-center justify-between gap-2">
                  <h2 className="text-sm font-semibold text-slate-900">AI Skill &amp; Fit Check</h2>
                  <button
                    type="button"
                    onClick={handleCheckMatch}
                    disabled={matchingLoading}
                    className="btn-secondary text-xs px-3 py-1.5"
                  >
                    <Sparkles className="h-3.5 w-3.5" />
                    {matchingLoading ? 'Analyzing...' : 'Check Match'}
                  </button>
                </div>

                {matchResult && (
                  <div className="space-y-3 pt-1">
                    <div className="flex items-center justify-between">
                      <span className="text-2xl font-bold text-indigo-600">
                        {matchResult.overallMatchScore}%
                      </span>
                      <AiProvenanceBadge
                        aiGenerated={matchResult.aiGenerated}
                        provider={matchResult.provider}
                      />
                    </div>
                    <p className="text-xs text-slate-600">{matchResult.matchExplanation}</p>

                    {matchResult.matchingSkills.length > 0 && (
                      <div>
                        <p className="text-xs font-medium text-emerald-700 mb-1">Matching Skills</p>
                        <div className="flex flex-wrap gap-1">
                          {matchResult.matchingSkills.map((s) => (
                            <span key={s} className="rounded bg-emerald-50 px-2 py-0.5 text-xs text-emerald-700">
                              {s}
                            </span>
                          ))}
                        </div>
                      </div>
                    )}

                    {matchResult.missingSkills.length > 0 && (
                      <div>
                        <p className="text-xs font-medium text-amber-700 mb-1">Missing Skills</p>
                        <div className="flex flex-wrap gap-1">
                          {matchResult.missingSkills.map((s) => (
                            <span key={s} className="rounded bg-amber-50 px-2 py-0.5 text-xs text-amber-700">
                              {s}
                            </span>
                          ))}
                        </div>
                      </div>
                    )}

                    {matchResult.improvementSuggestions.length > 0 && (
                      <ul className="list-disc pl-4 text-xs text-slate-600 space-y-1">
                        {matchResult.improvementSuggestions.map((tip, i) => (
                          <li key={i}>{tip}</li>
                        ))}
                      </ul>
                    )}
                    <p className="text-[11px] text-slate-400">{matchResult.disclaimer}</p>
                  </div>
                )}
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
};
