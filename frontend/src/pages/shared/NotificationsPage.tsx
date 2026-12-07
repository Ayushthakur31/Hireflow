import React, { useCallback, useEffect, useState } from 'react';
import { Bell, CheckCheck, Trash2 } from 'lucide-react';
import { notificationsApi } from '../../services/api/notificationsApi';
import { EmptyState, ErrorState, LoadingState, Pagination, StatusBadge } from '../../components/ui';
import { useToast } from '../../hooks';
import { extractApiError } from '../../utils/errors';
import { formatDateTime } from '../../utils/format';
import type { NotificationItem, PagedResponse } from '../../types';

export const NotificationsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<NotificationItem> | null>(null);
  const [onlyUnread, setOnlyUnread] = useState(false);
  const [unreadList, setUnreadList] = useState<NotificationItem[]>([]);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      if (onlyUnread) {
        const list = await notificationsApi.listUnread();
        setUnreadList(list);
      } else {
        const res = await notificationsApi.listMy(page, 15);
        setData(res);
      }
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [onlyUnread, page]);

  useEffect(() => {
    void load();
  }, [load]);

  const handleMarkRead = async (id: number) => {
    try {
      await notificationsApi.markAsRead(id);
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleMarkAllRead = async () => {
    try {
      const updated = await notificationsApi.markAllAsRead();
      showToast(`Marked ${updated} notification(s) as read`, 'success');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleDelete = async (id: number) => {
    try {
      await notificationsApi.delete(id);
      showToast('Notification deleted', 'info');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const items = onlyUnread ? unreadList : data?.content ?? [];

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Notifications</h1>
          <p className="text-sm text-slate-500">Application updates, shortlisting alerts, and interview reminders</p>
        </div>
        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => {
              setOnlyUnread((prev) => !prev);
              setPage(0);
            }}
            className="btn-secondary"
          >
            {onlyUnread ? 'Show All' : 'Unread Only'}
          </button>
          <button type="button" onClick={handleMarkAllRead} className="btn-primary">
            <CheckCheck className="h-4 w-4" /> Mark All Read
          </button>
        </div>
      </div>

      {loading && <LoadingState message="Loading notifications..." />}
      {!loading && error && <ErrorState message={error} onRetry={() => void load()} />}
      {!loading && !error && items.length === 0 && (
        <EmptyState
          title="No notifications"
          description={onlyUnread ? 'You have no unread alerts.' : 'Notifications will appear here as your hiring activity progresses.'}
        />
      )}

      {!loading && !error && items.length > 0 && (
        <div className="space-y-3">
          {items.map((n) => (
            <div
              key={n.id}
              className={`card p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-4 ${
                !n.read ? 'border-indigo-200 bg-indigo-50/30' : ''
              }`}
            >
              <div className="flex items-start gap-3">
                <div className={`rounded-lg p-2 mt-0.5 ${n.read ? 'bg-slate-100 text-slate-500' : 'bg-indigo-100 text-indigo-600'}`}>
                  <Bell className="h-4 w-4" />
                </div>
                <div className="space-y-1">
                  <div className="flex items-center gap-2 flex-wrap">
                    <h3 className="text-sm font-semibold text-slate-900">{n.title}</h3>
                    <StatusBadge value={n.type} />
                    {!n.read && (
                      <span className="rounded-full bg-indigo-600 px-2 py-0.5 text-[10px] font-semibold text-white">
                        New
                      </span>
                    )}
                  </div>
                  <p className="text-sm text-slate-600">{n.message}</p>
                  <p className="text-xs text-slate-400">{formatDateTime(n.createdAt)}</p>
                </div>
              </div>
              <div className="flex items-center gap-2 shrink-0">
                {!n.read && (
                  <button
                    type="button"
                    onClick={() => handleMarkRead(n.id)}
                    className="btn-secondary text-xs px-3 py-1.5"
                  >
                    Mark Read
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => handleDelete(n.id)}
                  className="btn-secondary text-xs px-2.5 py-1.5 text-rose-600 hover:bg-rose-50"
                  aria-label="Delete notification"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
          {!onlyUnread && data && (
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          )}
        </div>
      )}
    </div>
  );
};
