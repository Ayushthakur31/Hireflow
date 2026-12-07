import React, { useEffect, useState } from 'react';
import { Calendar, Clock, ExternalLink, MapPin, User } from 'lucide-react';
import { interviewsApi } from '../../services/api/interviewsApi';
import { EmptyState, ErrorState, LoadingState, Pagination, StatusBadge } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDateTime, formatEnumLabel } from '../../utils/format';
import type { InterviewItem, PagedResponse } from '../../types';

export const CandidateInterviewsPage: React.FC = () => {
  const [upcoming, setUpcoming] = useState<InterviewItem[]>([]);
  const [allData, setAllData] = useState<PagedResponse<InterviewItem> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [u, all] = await Promise.all([
        interviewsApi.getUpcoming(),
        interviewsApi.getMyInterviews(page, 10),
      ]);
      setUpcoming(u);
      setAllData(all);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, [page]);

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Interview Schedule</h1>
        <p className="text-sm text-slate-500">Upcoming rounds, meeting links, and historical interview records</p>
      </div>

      {loading && <LoadingState message="Loading interviews..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}

      {!loading && !error && (
        <>
          <div className="space-y-3">
            <h2 className="text-base font-semibold text-slate-900">Upcoming Interviews ({upcoming.length})</h2>
            {upcoming.length === 0 ? (
              <EmptyState
                title="No upcoming interviews"
                description="Scheduled and rescheduled interviews will appear here with joining instructions."
              />
            ) : (
              <div className="grid gap-4 md:grid-cols-2">
                {upcoming.map((item) => (
                  <div key={item.id} className="card p-5 space-y-3">
                    <div className="flex items-start justify-between gap-2">
                      <div>
                        <h3 className="font-semibold text-slate-900">{item.title}</h3>
                        <p className="text-xs text-slate-500">{item.jobTitle} • {item.companyName}</p>
                      </div>
                      <StatusBadge value={item.status} />
                    </div>
                    <div className="space-y-1.5 text-xs text-slate-600">
                      <p className="flex items-center gap-2">
                        <Calendar className="h-3.5 w-3.5 text-slate-400" /> {formatDateTime(item.scheduledAt)}
                      </p>
                      <p className="flex items-center gap-2">
                        <Clock className="h-3.5 w-3.5 text-slate-400" /> {item.durationMinutes} mins • {formatEnumLabel(item.interviewType)}
                      </p>
                      <p className="flex items-center gap-2">
                        <User className="h-3.5 w-3.5 text-slate-400" /> Interviewer: {item.interviewerName}
                      </p>
                      {item.locationDetails && (
                        <p className="flex items-center gap-2">
                          <MapPin className="h-3.5 w-3.5 text-slate-400" /> {item.locationDetails}
                        </p>
                      )}
                    </div>
                    {item.meetingLink && (
                      <a
                        href={item.meetingLink}
                        target="_blank"
                        rel="noreferrer"
                        className="btn-primary text-xs w-full"
                      >
                        Join Meeting <ExternalLink className="h-3.5 w-3.5" />
                      </a>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>

          {allData && allData.content.length > 0 && (
            <div className="card overflow-hidden">
              <div className="px-5 py-4 border-b border-slate-200">
                <h2 className="text-base font-semibold text-slate-900">All Interviews</h2>
              </div>
              <div className="overflow-x-auto">
                <table className="w-full text-sm text-left">
                  <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                    <tr>
                      <th className="px-5 py-3">Round</th>
                      <th className="px-5 py-3">Role &amp; Company</th>
                      <th className="px-5 py-3">Type</th>
                      <th className="px-5 py-3">Scheduled At</th>
                      <th className="px-5 py-3">Status</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100">
                    {allData.content.map((row) => (
                      <tr key={row.id}>
                        <td className="px-5 py-3 font-medium text-slate-900">{row.title}</td>
                        <td className="px-5 py-3 text-slate-600">{row.jobTitle} ({row.companyName})</td>
                        <td className="px-5 py-3 text-slate-600">{formatEnumLabel(row.interviewType)}</td>
                        <td className="px-5 py-3 text-slate-500">{formatDateTime(row.scheduledAt)}</td>
                        <td className="px-5 py-3"><StatusBadge value={row.status} /></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              <div className="px-5 pb-4">
                <Pagination page={allData.page} totalPages={allData.totalPages} onPageChange={setPage} />
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
};
