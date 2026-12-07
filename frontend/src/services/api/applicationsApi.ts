import { apiClient } from './client';
import type {
  ApiResponse,
  ApplicationItem,
  ApplicationStatus,
  ApplicationStatusHistoryItem,
  PagedResponse,
} from '../../types';

export const applicationsApi = {
  async apply(payload: {
    jobId: number;
    resumeId?: number | null;
    coverLetter?: string;
  }): Promise<ApplicationItem> {
    const res = await apiClient.post<ApiResponse<ApplicationItem>>('/applications', payload);
    return res.data.data;
  },

  async getMyApplications(page = 0, size = 20): Promise<PagedResponse<ApplicationItem>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<ApplicationItem>>>('/applications/me', {
      params: { page, size },
    });
    return res.data.data;
  },

  async getById(id: number): Promise<ApplicationItem> {
    const res = await apiClient.get<ApiResponse<ApplicationItem>>(`/applications/${id}`);
    return res.data.data;
  },

  async getForJob(
    jobId: number,
    status?: ApplicationStatus | '',
    page = 0,
    size = 20,
  ): Promise<PagedResponse<ApplicationItem>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<ApplicationItem>>>(
      `/applications/job/${jobId}`,
      { params: { status: status || undefined, page, size } },
    );
    return res.data.data;
  },

  async updateStatus(
    id: number,
    payload: { status: ApplicationStatus; remarks?: string; internalNotes?: string },
  ): Promise<ApplicationItem> {
    const res = await apiClient.patch<ApiResponse<ApplicationItem>>(
      `/applications/${id}/status`,
      payload,
    );
    return res.data.data;
  },

  async withdraw(id: number, remarks?: string): Promise<ApplicationItem> {
    const res = await apiClient.patch<ApiResponse<ApplicationItem>>(
      `/applications/${id}/withdraw`,
      remarks ? { remarks } : {},
    );
    return res.data.data;
  },

  async getHistory(id: number): Promise<ApplicationStatusHistoryItem[]> {
    const res = await apiClient.get<ApiResponse<ApplicationStatusHistoryItem[]>>(
      `/applications/${id}/history`,
    );
    return res.data.data;
  },
};
