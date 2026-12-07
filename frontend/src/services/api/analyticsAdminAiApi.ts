import { apiClient } from './client';
import type {
  AccountStatus,
  AdminAnalytics,
  AdminDashboard,
  AiCapabilities,
  ApiResponse,
  ApplicationItem,
  ApplicationStatus,
  CandidateAnalytics,
  CandidateRanking,
  Company,
  CompanyVerificationStatus,
  EmploymentType,
  GeneratedInterviewQuestions,
  GeneratedJobDescription,
  Job,
  JobStatus,
  PagedResponse,
  ParsedResume,
  RecruiterAnalytics,
  ResumeMatchResult,
  Role,
  UserSummary,
} from '../../types';

export const analyticsApi = {
  async getCandidate(): Promise<CandidateAnalytics> {
    const res = await apiClient.get<ApiResponse<CandidateAnalytics>>('/analytics/candidate');
    return res.data.data;
  },
  async getRecruiter(): Promise<RecruiterAnalytics> {
    const res = await apiClient.get<ApiResponse<RecruiterAnalytics>>('/analytics/recruiter');
    return res.data.data;
  },
  async getAdmin(): Promise<AdminAnalytics> {
    const res = await apiClient.get<ApiResponse<AdminAnalytics>>('/analytics/admin');
    return res.data.data;
  },
};

export const adminApi = {
  async getDashboard(): Promise<AdminDashboard> {
    const res = await apiClient.get<ApiResponse<AdminDashboard>>('/admin/dashboard');
    return res.data.data;
  },
  async listUsers(params: {
    keyword?: string;
    role?: Role | '';
    accountStatus?: AccountStatus | '';
    page?: number;
    size?: number;
  }): Promise<PagedResponse<UserSummary>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<UserSummary>>>('/admin/users', {
      params: {
        keyword: params.keyword || undefined,
        role: params.role || undefined,
        accountStatus: params.accountStatus || undefined,
        page: params.page ?? 0,
        size: params.size ?? 20,
      },
    });
    return res.data.data;
  },
  async activateUser(id: number, remarks?: string): Promise<UserSummary> {
    const res = await apiClient.patch<ApiResponse<UserSummary>>(
      `/admin/users/${id}/activate`,
      remarks ? { remarks } : {},
    );
    return res.data.data;
  },
  async deactivateUser(id: number, remarks?: string): Promise<UserSummary> {
    const res = await apiClient.patch<ApiResponse<UserSummary>>(
      `/admin/users/${id}/deactivate`,
      remarks ? { remarks } : {},
    );
    return res.data.data;
  },
  async listCompanies(
    keyword?: string,
    status?: CompanyVerificationStatus | '',
    page = 0,
    size = 20,
  ): Promise<PagedResponse<Company>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Company>>>('/admin/companies', {
      params: { keyword: keyword || undefined, status: status || undefined, page, size },
    });
    return res.data.data;
  },
  async verifyCompany(id: number, remarks?: string): Promise<Company> {
    const res = await apiClient.patch<ApiResponse<Company>>(
      `/admin/companies/${id}/verify`,
      remarks ? { remarks } : {},
    );
    return res.data.data;
  },
  async rejectCompany(id: number, remarks?: string): Promise<Company> {
    const res = await apiClient.patch<ApiResponse<Company>>(
      `/admin/companies/${id}/reject`,
      remarks ? { remarks } : {},
    );
    return res.data.data;
  },
  async listJobs(status?: JobStatus | '', page = 0, size = 20): Promise<PagedResponse<Job>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Job>>>('/admin/jobs', {
      params: { status: status || undefined, page, size },
    });
    return res.data.data;
  },
  async closeJob(id: number, remarks?: string): Promise<Job> {
    const res = await apiClient.patch<ApiResponse<Job>>(
      `/admin/jobs/${id}/close`,
      remarks ? { remarks } : {},
    );
    return res.data.data;
  },
  async listApplications(
    status?: ApplicationStatus | '',
    page = 0,
    size = 20,
  ): Promise<PagedResponse<ApplicationItem>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<ApplicationItem>>>(
      '/admin/applications',
      { params: { status: status || undefined, page, size } },
    );
    return res.data.data;
  },
};

export const aiApi = {
  async getCapabilities(): Promise<AiCapabilities> {
    const res = await apiClient.get<ApiResponse<AiCapabilities>>('/ai/capabilities');
    return res.data.data;
  },
  async parseStoredResume(resumeId: number): Promise<ParsedResume> {
    const res = await apiClient.post<ApiResponse<ParsedResume>>(`/ai/resumes/${resumeId}/parse`);
    return res.data.data;
  },
  async parseUploadedResume(file: File): Promise<ParsedResume> {
    const formData = new FormData();
    formData.append('file', file);
    const res = await apiClient.post<ApiResponse<ParsedResume>>('/ai/resumes/parse-upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return res.data.data;
  },
  async matchResumeToJob(payload: {
    jobId: number;
    candidateId?: number;
    resumeId?: number | null;
  }): Promise<ResumeMatchResult> {
    const res = await apiClient.post<ApiResponse<ResumeMatchResult>>('/ai/match', payload);
    return res.data.data;
  },
  async rankCandidates(jobId: number): Promise<CandidateRanking> {
    const res = await apiClient.get<ApiResponse<CandidateRanking>>(
      `/ai/jobs/${jobId}/rank-candidates`,
    );
    return res.data.data;
  },
  async generateJobDescription(payload: {
    jobTitle: string;
    requiredSkills: string[];
    minExperienceYears: number;
    location?: string;
    employmentType: EmploymentType;
  }): Promise<GeneratedJobDescription> {
    const res = await apiClient.post<ApiResponse<GeneratedJobDescription>>(
      '/ai/jobs/generate-description',
      payload,
    );
    return res.data.data;
  },
  async generateInterviewQuestions(payload: {
    jobId: number;
    candidateId?: number;
    focusSkills?: string[];
  }): Promise<GeneratedInterviewQuestions> {
    const res = await apiClient.post<ApiResponse<GeneratedInterviewQuestions>>(
      '/ai/interviews/generate-questions',
      payload,
    );
    return res.data.data;
  },
};
