import { apiClient } from './client';
import type { ApiResponse, ResumeItem } from '../../types';

export const resumesApi = {
  async upload(file: File, setAsPrimary = true): Promise<ResumeItem> {
    const formData = new FormData();
    formData.append('file', file);
    const res = await apiClient.post<ApiResponse<ResumeItem>>(
      `/resumes/upload?setAsPrimary=${setAsPrimary}`,
      formData,
      { headers: { 'Content-Type': 'multipart/form-data' } },
    );
    return res.data.data;
  },

  async getMyResumes(): Promise<ResumeItem[]> {
    const res = await apiClient.get<ApiResponse<ResumeItem[]>>('/resumes/my');
    return res.data.data;
  },

  async setPrimary(id: number): Promise<ResumeItem> {
    const res = await apiClient.patch<ApiResponse<ResumeItem>>(`/resumes/${id}/primary`);
    return res.data.data;
  },

  async download(id: number, filename?: string): Promise<void> {
    const res = await apiClient.get<Blob>(`/resumes/${id}`, { responseType: 'blob' });
    const blobUrl = URL.createObjectURL(res.data);
    const anchor = document.createElement('a');
    anchor.href = blobUrl;
    anchor.download = filename || `resume-${id}.pdf`;
    document.body.appendChild(anchor);
    anchor.click();
    anchor.remove();
    URL.revokeObjectURL(blobUrl);
  },

  async delete(id: number): Promise<void> {
    await apiClient.delete(`/resumes/${id}`);
  },
};
