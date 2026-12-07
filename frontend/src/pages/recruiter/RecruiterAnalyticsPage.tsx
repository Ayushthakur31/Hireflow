import React, { useEffect, useState } from 'react';
import { Bar, BarChart, CartesianGrid, Cell, Pie, PieChart, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { analyticsApi } from '../../services/api/analyticsAdminAiApi';
import { ErrorState, LoadingState, StatCard, StatusBadge } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatEnumLabel } from '../../utils/format';
import type { RecruiterAnalytics } from '../../types';

const COLORS = ['#4f46e5', '#0ea5e9', '#10b981', '#8b5cf6', '#059669', '#f43f5e', '#64748b'];

export const RecruiterAnalyticsPage: React.FC = () => {
  const [data, setData] = useState<RecruiterAnalytics | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      setData(await analyticsApi.getRecruiter());
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  if (loading) return <LoadingState message="Loading recruitment analytics..." />;
  if (error || !data) return <ErrorState message={error || 'Unable to load analytics'} onRetry={load} />;

  const statusData = Object.entries(data.applicationsByStatus).map(([name, value]) => ({
    name: formatEnumLabel(name),
    value,
  }));

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Recruitment Analytics</h1>
        <p className="text-sm text-slate-500">Funnel conversion rates, status distribution, and per-job applicant volume</p>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard label="Shortlist Rate" value={`${data.shortlistRatePercent}%`} />
        <StatCard label="Interview Rate" value={`${data.interviewRatePercent}%`} />
        <StatCard label="Offer / Select Rate" value={`${data.offerRatePercent}%`} />
        <StatCard label="Selected Candidates" value={data.selectedCandidates} />
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Application Status Distribution</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie data={statusData} dataKey="value" nameKey="name" cx="50%" cy="50%" outerRadius={90} label>
                  {statusData.map((_, idx) => (
                    <Cell key={idx} fill={COLORS[idx % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip />
              </PieChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Job Pipeline Performance</h2>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={data.jobStats.slice(0, 6)}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="jobTitle" tick={{ fontSize: 11 }} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Bar dataKey="totalApplications" name="Total" fill="#4f46e5" />
                <Bar dataKey="interviewCount" name="Interviews" fill="#8b5cf6" />
                <Bar dataKey="selectedCount" name="Selected" fill="#10b981" />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="card overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-200">
          <h2 className="text-base font-semibold text-slate-900">Job-Wise Breakdown</h2>
        </div>
        <div className="overflow-x-auto">
          <table className="w-full text-sm text-left">
            <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
              <tr>
                <th className="px-5 py-3">Job Title</th>
                <th className="px-5 py-3">Status</th>
                <th className="px-5 py-3">Total</th>
                <th className="px-5 py-3">Shortlisted</th>
                <th className="px-5 py-3">Interviews</th>
                <th className="px-5 py-3">Selected</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.jobStats.map((row) => (
                <tr key={row.jobId}>
                  <td className="px-5 py-3 font-medium text-slate-900">{row.jobTitle}</td>
                  <td className="px-5 py-3"><StatusBadge value={row.status} /></td>
                  <td className="px-5 py-3">{row.totalApplications}</td>
                  <td className="px-5 py-3">{row.shortlistedCount}</td>
                  <td className="px-5 py-3">{row.interviewCount}</td>
                  <td className="px-5 py-3">{row.selectedCount}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
