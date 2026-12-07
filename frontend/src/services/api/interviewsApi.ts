import { apiClient } from './client';
import type {
  ApiResponse,
  InterviewFeedbackItem,
  InterviewItem,
  InterviewStatus,
  InterviewType,
  PagedResponse,
  Recommendation,
} from '../../types';

export const interviewsApi = {
  async schedule(payload: {
    applicationId: number;
    title: string;
    interviewType: InterviewType;
    scheduledAt: string;
    durationMinutes: number;
    meetingLink?: string;
    locationDetails?: string;
    interviewerName: string;
    interviewerEmail?: string;
    notes?: string;
  }): Promise<InterviewItem> {
    const res = await apiClient.post<ApiResponse<InterviewItem>>('/interviews', payload);
    return res.data.data;
  },

  async getMyInterviews(page = 0, size = 20): Promise<PagedResponse<InterviewItem>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<InterviewItem>>>('/interviews/me', {
      params: { page, size },
    });
    return res.data.data;
  },

  async getUpcoming(): Promise<InterviewItem[]> {
    const res = await apiClient.get<ApiResponse<InterviewItem[]>>('/interviews/upcoming');
    return res.data.data;
  },

  async update(
    id: number,
    payload: Partial<{
      title: string;
      interviewType: InterviewType;
      scheduledAt: string;
      durationMinutes: number;
      meetingLink: string;
      locationDetails: string;
      interviewerName: string;
      interviewerEmail: string;
      status: InterviewStatus;
      notes: string;
    }>,
  ): Promise<InterviewItem> {
    const res = await apiClient.patch<ApiResponse<InterviewItem>>(`/interviews/${id}`, payload);
    return res.data.data;
  },

  async cancel(id: number, reason?: string): Promise<InterviewItem> {
    const res = await apiClient.patch<ApiResponse<InterviewItem>>(
      `/interviews/${id}/cancel`,
      reason ? { reason } : {},
    );
    return res.data.data;
  },

  async submitFeedback(
    id: number,
    payload: {
      technicalScore: number;
      communicationScore: number;
      problemSolvingScore: number;
      overallRating: number;
      recommendation: Recommendation;
      comments?: string;
    },
  ): Promise<InterviewFeedbackItem> {
    const res = await apiClient.post<ApiResponse<InterviewFeedbackItem>>(
      `/interviews/${id}/feedback`,
      payload,
    );
    return res.data.data;
  },

  async getFeedback(id: number): Promise<InterviewFeedbackItem[]> {
    const res = await apiClient.get<ApiResponse<InterviewFeedbackItem[]>>(
      `/interviews/${id}/feedback`,
    );
    return res.data.data;
  },
};
