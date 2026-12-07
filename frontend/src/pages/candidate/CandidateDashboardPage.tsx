import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Briefcase, Calendar, CheckCircle2, Clock, FileText } from 'lucide-react';
import {
  Area,
  AreaChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { analyticsApi } from '../../services/api/analyticsAdminAiApi';
import { interviewsApi } from '../../services/api/interviewsApi';
import { applicationsApi } from '../../services/api/applicationsApi';
import { ErrorState, LoadingState, StatCard, StatusBadge } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDate, formatDateTime, formatEnumLabel } from '../../utils/format';
import type { ApplicationItem, CandidateAnalytics, InterviewItem } from '../../types';

export const CandidateDashboardPage: React.FC = () => {
  const [analytics, setAnalytics] = useState<CandidateAnalytics | null>(null);
  const [upcoming, setUpcoming] = useState<InterviewItem[]>([]);
  const [recentApps, setRecentApps] = useState<ApplicationItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [a, u, apps] = await Promise.all([
        analyticsApi.getCandidate(),
        interviewsApi.getUpcoming(),
        applicationsApi.getMyApplications(0, 5),
      ]);
      setAnalytics(a);
      setUpcoming(u);
      setRecentApps(apps.content);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  if (loading) return <LoadingState message="Loading candidate dashboard..." />;
  if (error || !analytics) return <ErrorState message={error || 'Unable to load'} onRetry={load} />;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Candidate Dashboard</h1>
          <p className="text-sm text-slate-500">Track applications, upcoming interviews, and profile readiness</p>
        </div>
        <div className="flex gap-2">
          <Link to="/candidate/resumes" className="btn-secondary">
            <FileText className="h-4 w-4" /> Manage Resumes
          </Link>
          <Link to="/candidate/jobs" className="btn-primary">
            Browse Open Jobs
          </Link>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total Applications"
          value={analytics.totalApplications}
          icon={<Briefcase className="h-5 w-5" />}
        />
        <StatCard
          label="Under Review"
          value={analytics.underReviewApplications}
          icon={<Clock className="h-5 w-5" />}
        />
        <StatCard
          label="Shortlisted"
          value={analytics.shortlistedApplications}
          icon={<CheckCircle2 className="h-5 w-5" />}
        />
        <StatCard
          label="Upcoming Interviews"
          value={analytics.upcomingInterviews}
          icon={<Calendar className="h-5 w-5" />}
        />
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="card p-6 lg:col-span-2 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">14-Day Application Activity</h2>
          <div className="h-64">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={analytics.applicationActivity}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} tickFormatter={(v: string) => v.slice(5)} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Area
                  type="monotone"
                  dataKey="count"
                  stroke="#4f46e5"
                  fill="#e0e7ff"
                  strokeWidth={2}
                />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">Upcoming Interviews</h2>
            <Link to="/candidate/interviews" className="text-xs font-medium text-indigo-600 hover:underline">
              View all
            </Link>
          </div>
          {upcoming.length === 0 ? (
            <p className="text-sm text-slate-500">No upcoming interviews scheduled.</p>
          ) : (
            <div className="space-y-3">
              {upcoming.slice(0, 4).map((interview) => (
                <div key={interview.id} className="rounded-lg border border-slate-200 p-3 space-y-1">
                  <div className="flex items-center justify-between gap-2">
                    <p className="text-sm font-medium text-slate-900 truncate">{interview.title}</p>
                    <StatusBadge value={interview.interviewType} />
                  </div>
                  <p className="text-xs text-slate-600">
                    {interview.jobTitle} • {interview.companyName}
                  </p>
                  <p className="text-xs text-slate-500">{formatDateTime(interview.scheduledAt)}</p>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>

      <div className="card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-semibold text-slate-900">Recent Applications</h2>
          <Link to="/candidate/applications" className="text-xs font-medium text-indigo-600 hover:underline">
            Track all →
          </Link>
        </div>
        {recentApps.length === 0 ? (
          <p className="text-sm text-slate-500">You haven&apos;t applied to any jobs yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="py-2.5 pr-4">Role</th>
                  <th className="py-2.5 pr-4">Company</th>
                  <th className="py-2.5 pr-4">Applied</th>
                  <th className="py-2.5">Status</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {recentApps.map((app) => (
                  <tr key={app.id}>
                    <td className="py-3 pr-4 font-medium text-slate-900">{app.jobTitle}</td>
                    <td className="py-3 pr-4 text-slate-600">{app.companyName}</td>
                    <td className="py-3 pr-4 text-slate-500">{formatDate(app.appliedAt)}</td>
                    <td className="py-3">
                      <StatusBadge value={app.status} />
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>

      <div className="card p-5 flex flex-wrap gap-3 text-xs text-slate-600">
        {Object.entries(analytics.applicationsByStatus).map(([status, count]) => (
          <span key={status} className="rounded-md bg-slate-100 px-2.5 py-1">
            {formatEnumLabel(status)}: <strong>{count}</strong>
          </span>
        ))}
      </div>
    </div>
  );
};
