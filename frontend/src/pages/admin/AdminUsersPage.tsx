import React, { useCallback, useEffect, useState } from 'react';
import { Search, ShieldAlert, UserCheck } from 'lucide-react';
import { adminApi } from '../../services/api/analyticsAdminAiApi';
import { useAuth, useToast } from '../../hooks';
import {
  ConfirmDialog,
  EmptyState,
  ErrorState,
  LoadingState,
  Pagination,
  StatusBadge,
} from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDate } from '../../utils/format';
import type { AccountStatus, PagedResponse, Role, UserSummary } from '../../types';

export const AdminUsersPage: React.FC = () => {
  const { user: currentUser } = useAuth();
  const { showToast } = useToast();

  const [keyword, setKeyword] = useState('');
  const [role, setRole] = useState<Role | ''>('');
  const [status, setStatus] = useState<AccountStatus | ''>('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PagedResponse<UserSummary> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [deactivateTarget, setDeactivateTarget] = useState<UserSummary | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await adminApi.listUsers({
        keyword: keyword.trim() || undefined,
        role,
        accountStatus: status,
        page,
        size: 15,
      });
      setData(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [keyword, role, status, page]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleActivate = async (u: UserSummary) => {
    try {
      await adminApi.activateUser(u.id, 'Activated via admin console');
      showToast(`${u.fullName} activated`, 'success');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">User Management</h1>
        <p className="text-sm text-slate-500">Search users by name/email, filter by role or status, and manage account access</p>
      </div>

      <div className="card p-4 grid gap-3 sm:grid-cols-4">
        <div className="relative sm:col-span-2">
          <Search className="h-4 w-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            className="input-field pl-9"
            placeholder="Search by name or email..."
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(0);
            }}
          />
        </div>
        <select
          className="input-field"
          value={role}
          onChange={(e) => {
            setRole(e.target.value as Role | '');
            setPage(0);
          }}
        >
          <option value="">All Roles</option>
          <option value="CANDIDATE">Candidate</option>
          <option value="RECRUITER">Recruiter</option>
          <option value="ADMIN">Admin</option>
        </select>
        <select
          className="input-field"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as AccountStatus | '');
            setPage(0);
          }}
        >
          <option value="">All Statuses</option>
          <option value="ACTIVE">Active</option>
          <option value="SUSPENDED">Suspended</option>
          <option value="PENDING">Pending</option>
        </select>
      </div>

      {loading && <LoadingState message="Loading users..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState title="No users found" description="Try clearing or adjusting your search filters." />
      )}

      {!loading && !error && data && data.content.length > 0 && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">User</th>
                  <th className="px-5 py-3">Role</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Joined</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((u) => (
                  <tr key={u.id}>
                    <td className="px-5 py-3.5">
                      <p className="font-medium text-slate-900">{u.fullName}</p>
                      <p className="text-xs text-slate-500">{u.email}</p>
                    </td>
                    <td className="px-5 py-3.5 text-slate-700">{u.role}</td>
                    <td className="px-5 py-3.5"><StatusBadge value={u.accountStatus} /></td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDate(u.createdAt)}</td>
                    <td className="px-5 py-3.5 text-right">
                      {u.id === currentUser?.id ? (
                        <span className="text-xs text-slate-400">Current Admin</span>
                      ) : u.accountStatus === 'ACTIVE' ? (
                        <button
                          type="button"
                          onClick={() => setDeactivateTarget(u)}
                          className="btn-secondary text-xs px-3 py-1.5 text-rose-600"
                        >
                          <ShieldAlert className="h-3.5 w-3.5" /> Deactivate
                        </button>
                      ) : (
                        <button
                          type="button"
                          onClick={() => handleActivate(u)}
                          className="btn-primary text-xs px-3 py-1.5"
                        >
                          <UserCheck className="h-3.5 w-3.5" /> Activate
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

      <ConfirmDialog
        open={deactivateTarget !== null}
        title="Deactivate User Account"
        description={`Suspend ${deactivateTarget?.fullName} (${deactivateTarget?.email}) and revoke active refresh tokens?`}
        confirmLabel="Deactivate"
        danger
        onCancel={() => setDeactivateTarget(null)}
        onConfirm={async () => {
          if (!deactivateTarget) return;
          try {
            await adminApi.deactivateUser(deactivateTarget.id, 'Deactivated via admin console');
            showToast('User account deactivated', 'info');
            setDeactivateTarget(null);
            await load();
          } catch (err) {
            showToast(extractApiError(err).message, 'error');
          }
        }}
      />
    </div>
  );
};
