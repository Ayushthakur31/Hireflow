import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Briefcase, Calendar, CheckCircle2, PlusCircle, Users } from 'lucide-react';
import { Bar, BarChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { analyticsApi } from '../../services/api/analyticsAdminAiApi';
import { interviewsApi } from '../../services/api/interviewsApi';
import { ErrorState, LoadingState, StatCard } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDateTime } from '../../utils/format';
import type { InterviewItem, RecruiterAnalytics } from '../../types';

export const RecruiterDashboardPage: React.FC = () => {
  const [analytics, setAnalytics] = useState<RecruiterAnalytics | null>(null);
  const [upcoming, setUpcoming] = useState<InterviewItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const a = await analyticsApi.getRecruiter();
      setAnalytics(a);
      if (a.companyId) {
        const u = await interviewsApi.getUpcoming();
        setUpcoming(u);
      }
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  if (loading) return <LoadingState message="Loading recruiter dashboard..." />;
  if (error || !analytics) return <ErrorState message={error || 'Unable to load dashboard'} onRetry={load} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Recruiter Dashboard</h1>
          <p className="text-sm text-slate-500">
            {analytics.companyName ? `${analytics.companyName} hiring pipeline` : 'Associate or create a company to start posting jobs'}
          </p>
        </div>
        <div className="flex gap-2">
          <Link to="/recruiter/company" className="btn-secondary">Company Profile</Link>
          <Link to="/recruiter/jobs/new" className="btn-primary">
            <PlusCircle className="h-4 w-4" /> Create Job
          </Link>
        </div>
      </div>

      {!analytics.companyId && (
        <div className="card border-amber-200 bg-amber-50 p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div>
            <p className="text-sm font-semibold text-amber-900">Company profile required</p>
            <p className="text-xs text-amber-800">Create or join a company before creating job postings.</p>
          </div>
          <Link to="/recruiter/company" className="btn-primary shrink-0">Setup Company</Link>
        </div>
      )}

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Active Jobs" value={analytics.activeJobs} hint={`${analytics.totalJobs} total`} icon={<Briefcase className="h-5 w-5" />} />
        <StatCard label="Total Applicants" value={analytics.totalApplications} icon={<Users className="h-5 w-5" />} />
        <StatCard label="Shortlisted" value={analytics.shortlistedCandidates} hint={`${analytics.shortlistRatePercent}% rate`} icon={<CheckCircle2 className="h-5 w-5" />} />
        <StatCard label="Upcoming Interviews" value={analytics.upcomingInterviews} hint={`${analytics.interviewsScheduled} total`} icon={<Calendar className="h-5 w-5" />} />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="card p-6 lg:col-span-2 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Applicants by Job</h2>
          {analytics.jobStats.length === 0 ? (
            <p className="text-sm text-slate-500">No job application statistics yet.</p>
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={analytics.jobStats.slice(0, 6)}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                  <XAxis dataKey="jobTitle" tick={{ fontSize: 11 }} />
                  <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                  <Tooltip />
                  <Bar dataKey="totalApplications" name="Total" fill="#4f46e5" radius={[4, 4, 0, 0]} />
                  <Bar dataKey="shortlistedCount" name="Shortlisted" fill="#10b981" radius={[4, 4, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="card p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Upcoming Interviews</h2>
            <Link to="/recruiter/interviews" className="text-xs font-medium text-indigo-600 hover:underline">Manage</Link>
          </div>
          {upcoming.length === 0 ? (
            <p className="text-sm text-slate-500">No upcoming interviews.</p>
          ) : (
            <div className="space-y-3">
              {upcoming.slice(0, 4).map((item) => (
                <div key={item.id} className="rounded-lg border border-slate-200 p-3 space-y-1">
                  <p className="text-sm font-medium text-slate-900">{item.candidateName}</p>
                  <p className="text-xs text-slate-600">{item.title} • {item.jobTitle}</p>
                  <p className="text-xs text-slate-500">{formatDateTime(item.scheduledAt)}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
