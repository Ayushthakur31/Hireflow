import { apiClient } from './client';
import type { ApiResponse, NotificationItem, PagedResponse } from '../../types';

export const notificationsApi = {
  async listMy(page = 0, size = 20): Promise<PagedResponse<NotificationItem>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<NotificationItem>>>('/notifications/me', {
      params: { page, size },
    });
    return res.data.data;
  },

  async listUnread(): Promise<NotificationItem[]> {
    const res = await apiClient.get<ApiResponse<NotificationItem[]>>('/notifications/me/unread');
    return res.data.data;
  },

  async getUnreadCount(): Promise<number> {
    const res = await apiClient.get<ApiResponse<{ unreadCount: number }>>(
      '/notifications/me/unread-count',
    );
    return res.data.data.unreadCount;
  },

  async markAsRead(id: number): Promise<NotificationItem> {
    const res = await apiClient.patch<ApiResponse<NotificationItem>>(`/notifications/${id}/read`);
    return res.data.data;
  },

  async markAllAsRead(): Promise<number> {
    const res = await apiClient.patch<ApiResponse<{ updatedCount: number }>>(
      '/notifications/me/read-all',
    );
    return res.data.data.updatedCount;
  },

  async delete(id: number): Promise<void> {
    await apiClient.delete(`/notifications/${id}`);
  },
};
