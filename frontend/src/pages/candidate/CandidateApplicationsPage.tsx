import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { History, Undo2 } from 'lucide-react';
import { applicationsApi } from '../../services/api/applicationsApi';
import { useToast } from '../../hooks';
import {
  ConfirmDialog,
  EmptyState,
  ErrorState,
  LoadingState,
  Pagination,
  StatusBadge,
} from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDate, formatDateTime, formatEnumLabel } from '../../utils/format';
import type {
  ApplicationItem,
  ApplicationStatusHistoryItem,
  PagedResponse,
} from '../../types';

export const CandidateApplicationsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<ApplicationItem> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [selectedHistory, setSelectedHistory] = useState<{
    application: ApplicationItem;
    history: ApplicationStatusHistoryItem[];
  } | null>(null);
  const [withdrawTarget, setWithdrawTarget] = useState<ApplicationItem | null>(null);
  const [withdrawing, setWithdrawing] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await applicationsApi.getMyApplications(page, 10);
      setData(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleOpenHistory = async (app: ApplicationItem) => {
    try {
      const history = await applicationsApi.getHistory(app.id);
      setSelectedHistory({ application: app, history });
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const canWithdraw = (status: string) =>
    status !== 'WITHDRAWN' && status !== 'REJECTED' && status !== 'SELECTED';

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-2">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">My Applications</h1>
          <p className="text-sm text-slate-500">Track progress, inspect status history, or withdraw active applications</p>
        </div>
        <Link to="/candidate/jobs" className="btn-primary">
          Browse Jobs
        </Link>
      </div>

      {loading && <LoadingState message="Loading applications..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState
          title="No applications submitted"
          description="Browse open roles and submit your first application."
          action={
            <Link to="/candidate/jobs" className="btn-primary">
              Find Jobs
            </Link>
          }
        />
      )}

      {!loading && !error && data && data.content.length > 0 && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">Job Title</th>
                  <th className="px-5 py-3">Company</th>
                  <th className="px-5 py-3">Applied On</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((app) => (
                  <tr key={app.id} className="hover:bg-slate-50/70">
                    <td className="px-5 py-3.5 font-medium text-slate-900">
                      <Link to={`/candidate/jobs/${app.jobId}`} className="hover:text-indigo-600">
                        {app.jobTitle}
                      </Link>
                    </td>
                    <td className="px-5 py-3.5 text-slate-600">{app.companyName}</td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDate(app.appliedAt)}</td>
                    <td className="px-5 py-3.5">
                      <StatusBadge value={app.status} />
                    </td>
                    <td className="px-5 py-3.5 text-right space-x-2">
                      <button
                        type="button"
                        onClick={() => handleOpenHistory(app)}
                        className="btn-secondary text-xs px-3 py-1.5"
                      >
                        <History className="h-3.5 w-3.5" /> Timeline
                      </button>
                      {canWithdraw(app.status) && (
                        <button
                          type="button"
                          onClick={() => setWithdrawTarget(app)}
                          className="btn-secondary text-xs px-3 py-1.5 text-rose-600 hover:bg-rose-50"
                        >
                          <Undo2 className="h-3.5 w-3.5" /> Withdraw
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

      {selectedHistory && (
        <div className="card p-6 space-y-4 border-indigo-200">
          <div className="flex items-center justify-between">
            <div>
              <h2 className="text-base font-semibold text-slate-900">
                Status Timeline — {selectedHistory.application.jobTitle}
              </h2>
              <p className="text-xs text-slate-500">{selectedHistory.application.companyName}</p>
            </div>
            <button type="button" onClick={() => setSelectedHistory(null)} className="btn-secondary text-xs">
              Close
            </button>
          </div>
          <ol className="space-y-3 border-l-2 border-indigo-200 pl-4">
            {selectedHistory.history.map((item) => (
              <li key={item.id} className="space-y-0.5">
                <div className="flex flex-wrap items-center gap-2 text-xs">
                  {item.fromStatus && (
                    <>
                      <span className="text-slate-500">{formatEnumLabel(item.fromStatus)}</span>
                      <span>→</span>
                    </>
                  )}
                  <StatusBadge value={item.toStatus} />
                  <span className="text-slate-400">• {formatDateTime(item.changedAt)}</span>
                </div>
                {item.remarks && <p className="text-xs text-slate-600">{item.remarks}</p>}
              </li>
            ))}
          </ol>
        </div>
      )}

      <ConfirmDialog
        open={withdrawTarget !== null}
        title="Withdraw Application"
        description={`Withdraw your application for ${withdrawTarget?.jobTitle}? This action cannot be undone.`}
        confirmLabel="Withdraw Application"
        danger
        loading={withdrawing}
        onCancel={() => setWithdrawTarget(null)}
        onConfirm={async () => {
          if (!withdrawTarget) return;
          setWithdrawing(true);
          try {
            await applicationsApi.withdraw(withdrawTarget.id, 'Withdrawn by candidate via portal');
            showToast('Application withdrawn', 'info');
            setWithdrawTarget(null);
            await load();
          } catch (err) {
            showToast(extractApiError(err).message, 'error');
          } finally {
            setWithdrawing(false);
          }
        }}
      />
    </div>
  );
};
