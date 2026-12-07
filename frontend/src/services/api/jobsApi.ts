import { apiClient } from './client';
import type {
  ApiResponse,
  EmploymentType,
  Job,
  PagedResponse,
  WorkMode,
} from '../../types';

export interface JobSearchParams {
  keyword?: string;
  skills?: string[];
  location?: string;
  employmentType?: EmploymentType | '';
  workMode?: WorkMode | '';
  minExperience?: number | '';
  maxExperience?: number | '';
  minSalary?: number | '';
  maxSalary?: number | '';
  companyId?: number | '';
  page?: number;
  size?: number;
  sort?: string;
}

export interface CreateJobPayload {
  title: string;
  description: string;
  responsibilities?: string;
  qualifications?: string;
  requiredSkills: string[];
  preferredSkills: string[];
  minExperienceYears: number;
  maxExperienceYears?: number | null;
  employmentType: EmploymentType;
  workMode: WorkMode;
  location: string;
  salaryMin?: number | null;
  salaryMax?: number | null;
  salaryCurrency?: string;
  openingsCount?: number;
  applicationDeadline?: string | null;
  publishImmediately?: boolean;
}

export const jobsApi = {
  async listPublished(page = 0, size = 12): Promise<PagedResponse<Job>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Job>>>('/jobs', {
      params: { page, size },
    });
    return res.data.data;
  },

  async search(params: JobSearchParams): Promise<PagedResponse<Job>> {
    const cleanParams: Record<string, unknown> = {
      page: params.page ?? 0,
      size: params.size ?? 12,
      sort: params.sort ?? 'createdAt,desc',
    };
    if (params.keyword) cleanParams.keyword = params.keyword;
    if (params.location) cleanParams.location = params.location;
    if (params.employmentType) cleanParams.employmentType = params.employmentType;
    if (params.workMode) cleanParams.workMode = params.workMode;
    if (params.minExperience !== '' && params.minExperience !== undefined)
      cleanParams.minExperience = params.minExperience;
    if (params.maxExperience !== '' && params.maxExperience !== undefined)
      cleanParams.maxExperience = params.maxExperience;
    if (params.minSalary !== '' && params.minSalary !== undefined)
      cleanParams.minSalary = params.minSalary;
    if (params.maxSalary !== '' && params.maxSalary !== undefined)
      cleanParams.maxSalary = params.maxSalary;
    if (params.companyId) cleanParams.companyId = params.companyId;
    if (params.skills && params.skills.length > 0) cleanParams.skills = params.skills;

    const res = await apiClient.get<ApiResponse<PagedResponse<Job>>>('/jobs/search', {
      params: cleanParams,
      paramsSerializer: { indexes: null },
    });
    return res.data.data;
  },

  async getById(id: number): Promise<Job> {
    const res = await apiClient.get<ApiResponse<Job>>(`/jobs/${id}`);
    return res.data.data;
  },

  async create(payload: CreateJobPayload): Promise<Job> {
    const res = await apiClient.post<ApiResponse<Job>>('/jobs', payload);
    return res.data.data;
  },

  async update(id: number, payload: Partial<CreateJobPayload>): Promise<Job> {
    const res = await apiClient.patch<ApiResponse<Job>>(`/jobs/${id}`, payload);
    return res.data.data;
  },

  async publish(id: number): Promise<Job> {
    const res = await apiClient.patch<ApiResponse<Job>>(`/jobs/${id}/publish`);
    return res.data.data;
  },

  async close(id: number): Promise<Job> {
    const res = await apiClient.patch<ApiResponse<Job>>(`/jobs/${id}/close`);
    return res.data.data;
  },

  async archive(id: number): Promise<void> {
    await apiClient.delete(`/jobs/${id}`);
  },

  async getMyJobs(page = 0, size = 20): Promise<PagedResponse<Job>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Job>>>('/jobs/recruiter/me', {
      params: { page, size },
    });
    return res.data.data;
  },

  async getCompanyJobs(companyId: number, page = 0, size = 20): Promise<PagedResponse<Job>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Job>>>(`/jobs/company/${companyId}`, {
      params: { page, size },
    });
    return res.data.data;
  },
};
