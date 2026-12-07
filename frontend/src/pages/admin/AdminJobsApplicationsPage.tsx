import React, { useCallback, useEffect, useState } from 'react';
import { Lock } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { adminApi, analyticsApi } from '../../services/api/analyticsAdminAiApi';
import { useToast } from '../../hooks';
import { EmptyState, ErrorState, LoadingState, Pagination, StatCard, StatusBadge } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDate, formatEnumLabel } from '../../utils/format';
import type {
  AdminAnalytics,
  ApplicationItem,
  ApplicationStatus,
  Job,
  JobStatus,
  PagedResponse,
} from '../../types';

export const AdminJobsPage: React.FC = () => {
  const { showToast } = useToast();
  const [status, setStatus] = useState<JobStatus | ''>('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PagedResponse<Job> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await adminApi.listJobs(status, page, 15));
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [status, page]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleClose = async (job: Job) => {
    try {
      await adminApi.closeJob(job.id, 'Closed by platform moderator');
      showToast(`Closed "${job.title}"`, 'info');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Job Monitoring</h1>
          <p className="text-sm text-slate-500">Audit all job postings across companies</p>
        </div>
        <select
          className="input-field w-44"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as JobStatus | '');
            setPage(0);
          }}
        >
          <option value="">All Statuses</option>
          <option value="OPEN">Open</option>
          <option value="DRAFT">Draft</option>
          <option value="PAUSED">Paused</option>
          <option value="CLOSED">Closed</option>
          <option value="ARCHIVED">Archived</option>
        </select>
      </div>

      {loading && <LoadingState message="Loading platform jobs..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState title="No jobs found" description="No jobs match the selected filter." />
      )}

      {!loading && !error && data && data.content.length > 0 && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">Job</th>
                  <th className="px-5 py-3">Company</th>
                  <th className="px-5 py-3">Location</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Created</th>
                  <th className="px-5 py-3 text-right">Moderation</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((j) => (
                  <tr key={j.id}>
                    <td className="px-5 py-3.5 font-medium text-slate-900">{j.title}</td>
                    <td className="px-5 py-3.5 text-slate-600">{j.companyName}</td>
                    <td className="px-5 py-3.5 text-slate-600">{j.location}</td>
                    <td className="px-5 py-3.5"><StatusBadge value={j.status} /></td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDate(j.createdAt)}</td>
                    <td className="px-5 py-3.5 text-right">
                      {j.status === 'OPEN' && (
                        <button type="button" onClick={() => handleClose(j)} className="btn-secondary text-xs px-3 py-1.5 text-rose-600">
                          <Lock className="h-3.5 w-3.5" /> Close Job
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-5 pb-4">
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        </div>
      )}
    </div>
  );
};

export const AdminApplicationsPage: React.FC = () => {
  const [status, setStatus] = useState<ApplicationStatus | ''>('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PagedResponse<ApplicationItem> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await adminApi.listApplications(status, page, 15));
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [status, page]);

  useEffect(() => {
    void load();
  }, [load]);

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Application Monitoring</h1>
          <p className="text-sm text-slate-500">Read-only oversight of candidate applications across the platform</p>
        </div>
        <select
          className="input-field w-48"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as ApplicationStatus | '');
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
          <option value="WITHDRAWN">Withdrawn</option>
        </select>
      </div>

      {loading && <LoadingState message="Loading applications..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState title="No applications found" description="Applications matching this filter will appear here." />
      )}

      {!loading && !error && data && data.content.length > 0 && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">Candidate</th>
                  <th className="px-5 py-3">Job</th>
                  <th className="px-5 py-3">Company</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Applied</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((a) => (
                  <tr key={a.id}>
                    <td className="px-5 py-3.5">
                      <p className="font-medium text-slate-900">{a.candidateName}</p>
                      <p className="text-xs text-slate-500">{a.candidateEmail}</p>
                    </td>
                    <td className="px-5 py-3.5 text-slate-700">{a.jobTitle}</td>
                    <td className="px-5 py-3.5 text-slate-600">{a.companyName}</td>
                    <td className="px-5 py-3.5"><StatusBadge value={a.status} /></td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDate(a.appliedAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-5 pb-4">
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        </div>
      )}
    </div>
  );
};

export const AdminAnalyticsPage: React.FC = () => {
  const [data, setData] = useState<AdminAnalytics | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await analyticsApi.getAdmin());
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  if (loading) return <LoadingState message="Loading platform analytics..." />;
  if (error || !data) return <ErrorState message={error || 'Unable to load'} onRetry={load} />;

  const statusChart = Object.entries(data.applicationsByStatus).map(([name, value]) => ({
    name: formatEnumLabel(name),
    value,
  }));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Platform Analytics</h1>
        <p className="text-sm text-slate-500">Organization, role, and hiring funnel metrics across HireFlow</p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Candidates" value={data.totalCandidates} />
        <StatCard label="Recruiters" value={data.totalRecruiters} />
        <StatCard label="Verified Companies" value={data.verifiedCompanies} hint={`${data.rejectedCompanies} rejected`} />
        <StatCard label="Active Jobs" value={data.activeJobs} hint={`${data.totalJobs} total`} />
      </div>

      <div className="card p-6 space-y-4">
        <h2 className="text-base font-semibold text-slate-900">Applications by Stage</h2>
        <div className="h-72">
          <ResponsiveContainer width="100%" height="100%">
            <BarChart data={statusChart}>
              <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
              <XAxis dataKey="name" tick={{ fontSize: 11 }} />
              <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
              <Tooltip />
              <Bar dataKey="value" name="Applications" fill="#4f46e5" radius={[4, 4, 0, 0]} />
            </BarChart>
          </ResponsiveContainer>
        </div>
      </div>
    </div>
  );
};
