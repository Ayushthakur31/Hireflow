import React, { useCallback, useEffect, useState } from 'react';
import { CheckCircle2, Search, XCircle } from 'lucide-react';
import { adminApi } from '../../services/api/analyticsAdminAiApi';
import { useToast } from '../../hooks';
import { EmptyState, ErrorState, LoadingState, Pagination, StatusBadge } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDate } from '../../utils/format';
import type { Company, CompanyVerificationStatus, PagedResponse } from '../../types';

export const AdminCompaniesPage: React.FC = () => {
  const { showToast } = useToast();
  const [keyword, setKeyword] = useState('');
  const [status, setStatus] = useState<CompanyVerificationStatus | ''>('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState<PagedResponse<Company> | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await adminApi.listCompanies(keyword.trim() || undefined, status, page, 15);
      setData(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [keyword, status, page]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleVerify = async (company: Company) => {
    try {
      await adminApi.verifyCompany(company.id, 'Verified by platform admin');
      showToast(`${company.name} verified`, 'success');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleReject = async (company: Company) => {
    try {
      await adminApi.rejectCompany(company.id, 'Insufficient verification details');
      showToast(`${company.name} verification rejected`, 'info');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Company Verification</h1>
        <p className="text-sm text-slate-500">Review employer profiles and approve or reject verification requests</p>
      </div>

      <div className="card p-4 grid gap-3 sm:grid-cols-3">
        <div className="relative sm:col-span-2">
          <Search className="h-4 w-4 text-slate-400 absolute left-3 top-2.5" />
          <input
            className="input-field pl-9"
            placeholder="Search companies by name..."
            value={keyword}
            onChange={(e) => {
              setKeyword(e.target.value);
              setPage(0);
            }}
          />
        </div>
        <select
          className="input-field"
          value={status}
          onChange={(e) => {
            setStatus(e.target.value as CompanyVerificationStatus | '');
            setPage(0);
          }}
        >
          <option value="">All Verification States</option>
          <option value="PENDING">Pending</option>
          <option value="VERIFIED">Verified</option>
          <option value="REJECTED">Rejected</option>
        </select>
      </div>

      {loading && <LoadingState message="Loading companies..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState title="No companies found" description="Registered companies will appear here for review." />
      )}

      {!loading && !error && data && data.content.length > 0 && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">Company</th>
                  <th className="px-5 py-3">Industry &amp; HQ</th>
                  <th className="px-5 py-3">Website</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3">Created</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((c) => (
                  <tr key={c.id}>
                    <td className="px-5 py-3.5 font-medium text-slate-900">{c.name}</td>
                    <td className="px-5 py-3.5 text-slate-600">{c.industry || '—'} • {c.headquarters || '—'}</td>
                    <td className="px-5 py-3.5 text-slate-600">
                      {c.website ? (
                        <a href={c.website} target="_blank" rel="noreferrer" className="text-indigo-600 hover:underline">
                          {c.website}
                        </a>
                      ) : '—'}
                    </td>
                    <td className="px-5 py-3.5"><StatusBadge value={c.verificationStatus} /></td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDate(c.createdAt)}</td>
                    <td className="px-5 py-3.5 text-right space-x-2 whitespace-nowrap">
                      {c.verificationStatus !== 'VERIFIED' && (
                        <button type="button" onClick={() => handleVerify(c)} className="btn-primary text-xs px-3 py-1.5">
                          <CheckCircle2 className="h-3.5 w-3.5" /> Verify
                        </button>
                      )}
                      {c.verificationStatus !== 'REJECTED' && (
                        <button type="button" onClick={() => handleReject(c)} className="btn-secondary text-xs px-3 py-1.5 text-rose-600">
                          <XCircle className="h-3.5 w-3.5" /> Reject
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
