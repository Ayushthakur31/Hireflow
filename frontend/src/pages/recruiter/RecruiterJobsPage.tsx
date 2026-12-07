import React, { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { Archive, Edit, Eye, Lock, PlusCircle, Send, Users } from 'lucide-react';
import { jobsApi } from '../../services/api/jobsApi';
import { recruiterCompanyApi } from '../../services/api/recruiterCompanyApi';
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
import { formatDate, formatEnumLabel } from '../../utils/format';
import type { Job, PagedResponse } from '../../types';

export const RecruiterJobsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<Job> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [archiveTarget, setArchiveTarget] = useState<Job | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const me = await recruiterCompanyApi.getMyRecruiter();
      const res = me.company
        ? await jobsApi.getCompanyJobs(me.company.id, page, 10)
        : await jobsApi.getMyJobs(page, 10);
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

  const handlePublish = async (id: number) => {
    try {
      await jobsApi.publish(id);
      showToast('Job published', 'success');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleClose = async (id: number) => {
    try {
      await jobsApi.close(id);
      showToast('Job closed', 'info');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Manage Jobs</h1>
          <p className="text-sm text-slate-500">Create, publish, edit, close, and screen applicants for company jobs</p>
        </div>
        <Link to="/recruiter/jobs/new" className="btn-primary">
          <PlusCircle className="h-4 w-4" /> Create Job
        </Link>
      </div>

      {loading && <LoadingState message="Loading company jobs..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState
          title="No jobs posted yet"
          description="Create your first job posting using structured fields or the AI Job Description Generator."
          action={
            <Link to="/recruiter/jobs/new" className="btn-primary">
              Create First Job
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
                  <th className="px-5 py-3">Title</th>
                  <th className="px-5 py-3">Location &amp; Mode</th>
                  <th className="px-5 py-3">Deadline</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((job) => (
                  <tr key={job.id} className="hover:bg-slate-50/60">
                    <td className="px-5 py-3.5 font-medium text-slate-900">{job.title}</td>
                    <td className="px-5 py-3.5 text-slate-600">
                      {job.location} • {formatEnumLabel(job.workMode)}
                    </td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDate(job.applicationDeadline)}</td>
                    <td className="px-5 py-3.5"><StatusBadge value={job.status} /></td>
                    <td className="px-5 py-3.5 text-right space-x-1.5 whitespace-nowrap">
                      <Link
                        to={`/recruiter/jobs/${job.id}/applications`}
                        className="btn-primary text-xs px-2.5 py-1.5"
                      >
                        <Users className="h-3.5 w-3.5" /> Applicants
                      </Link>
                      <Link
                        to={`/recruiter/jobs/${job.id}/edit`}
                        className="btn-secondary text-xs px-2.5 py-1.5"
                      >
                        <Edit className="h-3.5 w-3.5" /> Edit
                      </Link>
                      {job.status !== 'OPEN' && job.status !== 'ARCHIVED' && (
                        <button
                          type="button"
                          onClick={() => handlePublish(job.id)}
                          className="btn-secondary text-xs px-2.5 py-1.5"
                        >
                          <Send className="h-3.5 w-3.5" /> Publish
                        </button>
                      )}
                      {job.status === 'OPEN' && (
                        <button
                          type="button"
                          onClick={() => handleClose(job.id)}
                          className="btn-secondary text-xs px-2.5 py-1.5"
                        >
                          <Lock className="h-3.5 w-3.5" /> Close
                        </button>
                      )}
                      <Link to={`/jobs/${job.id}`} className="btn-secondary text-xs px-2.5 py-1.5">
                        <Eye className="h-3.5 w-3.5" />
                      </Link>
                      {job.status !== 'ARCHIVED' && (
                        <button
                          type="button"
                          onClick={() => setArchiveTarget(job)}
                          className="btn-secondary text-xs px-2.5 py-1.5 text-rose-600"
                          aria-label="Archive job"
                        >
                          <Archive className="h-3.5 w-3.5" />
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
        open={archiveTarget !== null}
        title="Archive Job Posting"
        description={`Archive "${archiveTarget?.title}"? Archived jobs cannot be edited or republished.`}
        confirmLabel="Archive"
        danger
        onCancel={() => setArchiveTarget(null)}
        onConfirm={async () => {
          if (!archiveTarget) return;
          try {
            await jobsApi.archive(archiveTarget.id);
            showToast('Job archived', 'info');
            setArchiveTarget(null);
            await load();
          } catch (err) {
            showToast(extractApiError(err).message, 'error');
          }
        }}
      />
    </div>
  );
};
