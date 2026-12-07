import React, { useCallback, useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, Calendar, Download, Sparkles, User } from 'lucide-react';
import { applicationsApi } from '../../services/api/applicationsApi';
import { jobsApi } from '../../services/api/jobsApi';
import { resumesApi } from '../../services/api/resumesApi';
import { candidateApi } from '../../services/api/candidateApi';
import { interviewsApi } from '../../services/api/interviewsApi';
import { aiApi } from '../../services/api/analyticsAdminAiApi';
import { useToast } from '../../hooks';
import { EmptyState, ErrorState, LoadingState, Pagination, StatusBadge } from '../../components/ui';
import { AiProvenanceBadge } from '../../components/AiProvenanceBadge';
import { extractApiError } from '../../utils/errors';
import { formatDate } from '../../utils/format';
import type {
  ApplicationItem,
  ApplicationStatus,
  CandidateProfile,
  CandidateRanking,
  InterviewType,
  Job,
  PagedResponse,
} from '../../types';

export const RecruiterJobApplicantsPage: React.FC = () => {
  const { jobId } = useParams();
  const numericJobId = Number(jobId);
  const { showToast } = useToast();

  const [job, setJob] = useState<Job | null>(null);
  const [apps, setApps] = useState<PagedResponse<ApplicationItem> | null>(null);
  const [statusFilter, setStatusFilter] = useState<ApplicationStatus | ''>('');
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [ranking, setRanking] = useState<CandidateRanking | null>(null);
  const [rankingLoading, setRankingLoading] = useState(false);

  const [selectedCandidate, setSelectedCandidate] = useState<CandidateProfile | null>(null);
  const [scheduleApp, setScheduleApp] = useState<ApplicationItem | null>(null);
  const [interviewForm, setInterviewForm] = useState({
    title: 'Technical Round 1',
    interviewType: 'TECHNICAL' as InterviewType,
    scheduledAt: '',
    durationMinutes: 60,
    meetingLink: 'https://meet.hireflow.dev/interview',
    interviewerName: '',
    interviewerEmail: '',
  });

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const [j, a] = await Promise.all([
        jobsApi.getById(numericJobId),
        applicationsApi.getForJob(numericJobId, statusFilter, page, 12),
      ]);
      setJob(j);
      setApps(a);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [numericJobId, statusFilter, page]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleStatusChange = async (applicationId: number, status: ApplicationStatus) => {
    try {
      await applicationsApi.updateStatus(applicationId, { status });
      showToast(`Status updated to ${status}`, 'success');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleRank = async () => {
    setRankingLoading(true);
    try {
      const res = await aiApi.rankCandidates(numericJobId);
      setRanking(res);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setRankingLoading(false);
    }
  };

  const handleViewCandidate = async (candidateId: number) => {
    try {
      const profile = await candidateApi.getById(candidateId);
      setSelectedCandidate(profile);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleScheduleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!scheduleApp) return;
    try {
      await interviewsApi.schedule({
        applicationId: scheduleApp.id,
        title: interviewForm.title,
        interviewType: interviewForm.interviewType,
        scheduledAt: new Date(interviewForm.scheduledAt).toISOString(),
        durationMinutes: Number(interviewForm.durationMinutes),
        meetingLink: interviewForm.meetingLink || undefined,
        interviewerName: interviewForm.interviewerName,
        interviewerEmail: interviewForm.interviewerEmail || undefined,
      });
      showToast('Interview scheduled', 'success');
      setScheduleApp(null);
      await load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <div className="space-y-6">
      <Link to="/recruiter/jobs" className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900">
        <ArrowLeft className="h-4 w-4" /> Back to Jobs
      </Link>

      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">
            {job ? `Applicants — ${job.title}` : 'Job Applicants'}
          </h1>
          <p className="text-sm text-slate-500">Screen candidates, download resumes, rank applicants, and schedule interviews</p>
        </div>
        <div className="flex items-center gap-2">
          <select
            className="input-field w-44"
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value as ApplicationStatus | '');
              setPage(0);
            }}
          >
            <option value="">All Statuses</option>
            <option value="APPLIED">Applied</option>
            <option value="UNDER_REVIEW">Under Review</option>
            <option value="SHORTLISTED">Shortlisted</option>
            <option value="INTERVIEW_SCHEDULED">Interview Scheduled</option>
            <option value="SELECTED">Selected</option>
            <option value="REJECTED">Rejected</option>
          </select>
          <button type="button" onClick={handleRank} disabled={rankingLoading} className="btn-secondary shrink-0">
            <Sparkles className="h-4 w-4 text-indigo-600" />
            {rankingLoading ? 'Ranking...' : 'Rank Applicants'}
          </button>
        </div>
      </div>

      {ranking && (
        <div className="card p-6 space-y-4 border-indigo-200">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Advisory Candidate Ranking</h2>
              <p className="text-xs text-slate-500">{ranking.disclaimer}</p>
            </div>
            <AiProvenanceBadge aiGenerated={ranking.aiGenerated} provider={ranking.provider} />
          </div>
          {ranking.rankedCandidates.length === 0 ? (
            <p className="text-sm text-slate-500">No applicants to rank yet.</p>
          ) : (
            <div className="space-y-2">
              {ranking.rankedCandidates.map((item) => (
                <div key={item.applicationId} className="rounded-lg border border-slate-200 p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="rounded-full bg-indigo-600 text-white px-2 py-0.5 text-xs font-semibold">
                        #{item.rank}
                      </span>
                      <span className="font-semibold text-sm text-slate-900">{item.candidateName}</span>
                      <StatusBadge value={item.applicationStatus} />
                    </div>
                    <p className="text-xs text-slate-600 mt-1">{item.explanation}</p>
                    <p className="text-[11px] text-slate-500 mt-0.5">
                      Matching: {item.matchingSkills.join(', ') || 'None'} • Missing: {item.missingSkills.join(', ') || 'None'}
                    </p>
                  </div>
                  <span className="text-lg font-bold text-indigo-700 shrink-0">{item.matchScore}%</span>
                </div>
              ))}
            </div>
          )}
        </div>
      )}

      {loading && <LoadingState message="Loading applicants..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && apps && apps.content.length === 0 && (
        <EmptyState title="No applicants found" description="Applicants who apply to this role will appear here." />
      )}

      {!loading && !error && apps && apps.content.length > 0 && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">Candidate</th>
                  <th className="px-5 py-3">Experience</th>
                  <th className="px-5 py-3">Applied</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {apps.content.map((app) => (
                  <tr key={app.id}>
                    <td className="px-5 py-3.5">
                      <p className="font-medium text-slate-900">{app.candidateName}</p>
                      <p className="text-xs text-slate-500">{app.candidateHeadline || app.candidateEmail}</p>
                    </td>
                    <td className="px-5 py-3.5 text-slate-600">{app.candidateExperienceYears ?? 0} yrs</td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDate(app.appliedAt)}</td>
                    <td className="px-5 py-3.5"><StatusBadge value={app.status} /></td>
                    <td className="px-5 py-3.5 text-right space-x-1.5 whitespace-nowrap">
                      <button
                        type="button"
                        onClick={() => handleViewCandidate(app.candidateId)}
                        className="btn-secondary text-xs px-2.5 py-1.5"
                      >
                        <User className="h-3.5 w-3.5" /> Profile
                      </button>
                      {app.resumeId && (
                        <button
                          type="button"
                          onClick={() => resumesApi.download(app.resumeId!, `${app.candidateName}-resume.pdf`)}
                          className="btn-secondary text-xs px-2.5 py-1.5"
                        >
                          <Download className="h-3.5 w-3.5" /> Resume
                        </button>
                      )}
                      {app.status === 'APPLIED' && (
                        <button
                          type="button"
                          onClick={() => handleStatusChange(app.id, 'UNDER_REVIEW')}
                          className="btn-secondary text-xs px-2.5 py-1.5"
                        >
                          Review
                        </button>
                      )}
                      {(app.status === 'APPLIED' || app.status === 'UNDER_REVIEW') && (
                        <button
                          type="button"
                          onClick={() => handleStatusChange(app.id, 'SHORTLISTED')}
                          className="btn-primary text-xs px-2.5 py-1.5"
                        >
                          Shortlist
                        </button>
                      )}
                      {app.status !== 'REJECTED' && app.status !== 'SELECTED' && app.status !== 'WITHDRAWN' && (
                        <>
                          <button
                            type="button"
                            onClick={() => setScheduleApp(app)}
                            className="btn-secondary text-xs px-2.5 py-1.5"
                          >
                            <Calendar className="h-3.5 w-3.5" /> Interview
                          </button>
                          <button
                            type="button"
                            onClick={() => handleStatusChange(app.id, 'REJECTED')}
                            className="btn-secondary text-xs px-2.5 py-1.5 text-rose-600"
                          >
                            Reject
                          </button>
                        </>
                      )}
                      {(app.status === 'SHORTLISTED' || app.status === 'INTERVIEW_SCHEDULED') && (
                        <button
                          type="button"
                          onClick={() => handleStatusChange(app.id, 'SELECTED')}
                          className="btn-primary text-xs px-2.5 py-1.5"
                        >
                          Select
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-5 pb-4">
            <Pagination page={apps.page} totalPages={apps.totalPages} onPageChange={setPage} />
          </div>
        </div>
      )}

      {selectedCandidate && (
        <div className="card p-6 space-y-3 border-indigo-200">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900">{selectedCandidate.fullName}</h2>
              <p className="text-xs text-slate-500">{selectedCandidate.email} • {selectedCandidate.location || 'Location N/A'}</p>
            </div>
            <button type="button" onClick={() => setSelectedCandidate(null)} className="btn-secondary text-xs">
              Close
            </button>
          </div>
          {selectedCandidate.summary && <p className="text-sm text-slate-700">{selectedCandidate.summary}</p>}
          <div className="flex flex-wrap gap-1.5">
            {selectedCandidate.skills.map((s) => (
              <span key={s.id} className="rounded bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700">
                {s.skillName}
              </span>
            ))}
          </div>
        </div>
      )}

      {scheduleApp && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form onSubmit={handleScheduleSubmit} className="card w-full max-w-md p-6 space-y-4">
            <h2 className="text-base font-semibold text-slate-900">
              Schedule Interview — {scheduleApp.candidateName}
            </h2>
            <div className="space-y-3">
              <input className="input-field" required placeholder="Interview Title" value={interviewForm.title} onChange={(e) => setInterviewForm({ ...interviewForm, title: e.target.value })} />
              <div className="grid grid-cols-2 gap-3">
                <select className="input-field" value={interviewForm.interviewType} onChange={(e) => setInterviewForm({ ...interviewForm, interviewType: e.target.value as InterviewType })}>
                  <option value="TECHNICAL">Technical</option>
                  <option value="HR">HR</option>
                  <option value="MANAGERIAL">Managerial</option>
                  <option value="ONLINE">Online</option>
                  <option value="OFFLINE">Offline</option>
                </select>
                <input type="number" min={15} max={480} className="input-field" value={interviewForm.durationMinutes} onChange={(e) => setInterviewForm({ ...interviewForm, durationMinutes: Number(e.target.value) })} />
              </div>
              <input type="datetime-local" required className="input-field" value={interviewForm.scheduledAt} onChange={(e) => setInterviewForm({ ...interviewForm, scheduledAt: e.target.value })} />
              <input className="input-field" placeholder="Meeting Link (https://...)" value={interviewForm.meetingLink} onChange={(e) => setInterviewForm({ ...interviewForm, meetingLink: e.target.value })} />
              <input className="input-field" required placeholder="Interviewer Name" value={interviewForm.interviewerName} onChange={(e) => setInterviewForm({ ...interviewForm, interviewerName: e.target.value })} />
              <input type="email" className="input-field" placeholder="Interviewer Email (optional)" value={interviewForm.interviewerEmail} onChange={(e) => setInterviewForm({ ...interviewForm, interviewerEmail: e.target.value })} />
            </div>
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setScheduleApp(null)} className="btn-secondary">Cancel</button>
              <button type="submit" className="btn-primary">Schedule</button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
};
