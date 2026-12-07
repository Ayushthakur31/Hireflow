import React, { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Briefcase, Building2, ShieldCheck, Users } from 'lucide-react';
import { Area, AreaChart, CartesianGrid, ResponsiveContainer, Tooltip, XAxis, YAxis } from 'recharts';
import { adminApi, aiApi } from '../../services/api/analyticsAdminAiApi';
import { ErrorState, LoadingState, StatCard } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDateTime } from '../../utils/format';
import type { AdminDashboard, AiCapabilities } from '../../types';

export const AdminDashboardPage: React.FC = () => {
  const [dashboard, setDashboard] = useState<AdminDashboard | null>(null);
  const [aiCap, setAiCap] = useState<AiCapabilities | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [d, ai] = await Promise.all([adminApi.getDashboard(), aiApi.getCapabilities()]);
      setDashboard(d);
      setAiCap(ai);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  if (loading) return <LoadingState message="Loading platform overview..." />;
  if (error || !dashboard) return <ErrorState message={error || 'Unable to load dashboard'} onRetry={load} />;

  const { analytics, recentAuditLogs } = dashboard;

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Admin Governance Overview</h1>
          <p className="text-sm text-slate-500">Platform telemetry, company verification queue, and audit trail</p>
        </div>
        <div className="flex gap-2">
          <Link to="/admin/companies" className="btn-secondary">
            Pending Verifications ({analytics.pendingCompanyVerifications})
          </Link>
          <Link to="/admin/users" className="btn-primary">Manage Users</Link>
        </div>
      </div>

      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total Users"
          value={analytics.totalUsers}
          hint={`${analytics.totalCandidates} candidates • ${analytics.totalRecruiters} recruiters`}
          icon={<Users className="h-5 w-5" />}
        />
        <StatCard
          label="Companies"
          value={analytics.totalCompanies}
          hint={`${analytics.verifiedCompanies} verified • ${analytics.pendingCompanyVerifications} pending`}
          icon={<Building2 className="h-5 w-5" />}
        />
        <StatCard
          label="Active Jobs"
          value={analytics.activeJobs}
          hint={`${analytics.totalJobs} total jobs`}
          icon={<Briefcase className="h-5 w-5" />}
        />
        <StatCard
          label="Applications"
          value={analytics.totalApplications}
          icon={<ShieldCheck className="h-5 w-5" />}
        />
      </div>

      {aiCap && (
        <div className="card p-4 flex flex-wrap items-center justify-between gap-2 text-xs text-slate-600">
          <span>
            AI Engine: <strong className="text-slate-900">{aiCap.activeProvider}</strong> ({aiCap.activeModel}) • Advisory-only: {String(aiCap.advisoryOnly)}
          </span>
          <span className="text-slate-400">{aiCap.springAiReadyNote}</span>
        </div>
      )}

      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">14-Day User Registrations</h2>
          <div className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={analytics.userRegistrationTrends}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} tickFormatter={(v: string) => v.slice(5)} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Area type="monotone" dataKey="count" stroke="#4f46e5" fill="#e0e7ff" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">14-Day Recruitment Activity</h2>
          <div className="h-60">
            <ResponsiveContainer width="100%" height="100%">
              <AreaChart data={analytics.recruitmentActivityTrends}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
                <XAxis dataKey="date" tick={{ fontSize: 11 }} tickFormatter={(v: string) => v.slice(5)} />
                <YAxis allowDecimals={false} tick={{ fontSize: 11 }} />
                <Tooltip />
                <Area type="monotone" dataKey="count" stroke="#10b981" fill="#d1fae5" />
              </AreaChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      <div className="card overflow-hidden">
        <div className="px-5 py-4 border-b border-slate-200">
          <h2 className="text-base font-semibold text-slate-900">Recent Admin Audit Logs</h2>
        </div>
        {recentAuditLogs.length === 0 ? (
          <p className="p-5 text-sm text-slate-500">No administrative actions recorded yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">Action</th>
                  <th className="px-5 py-3">Target</th>
                  <th className="px-5 py-3">Admin</th>
                  <th className="px-5 py-3">Remarks</th>
                  <th className="px-5 py-3">Timestamp</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {recentAuditLogs.map((log) => (
                  <tr key={log.id}>
                    <td className="px-5 py-3 font-medium text-slate-900">{log.action}</td>
                    <td className="px-5 py-3 text-slate-600">{log.targetType} #{log.targetId}</td>
                    <td className="px-5 py-3 text-slate-600">{log.adminEmail}</td>
                    <td className="px-5 py-3 text-slate-500">{log.remarks || '—'}</td>
                    <td className="px-5 py-3 text-slate-500">{formatDateTime(log.createdAt)}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </div>
    </div>
  );
};
