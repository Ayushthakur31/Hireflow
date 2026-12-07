import { apiClient } from './client';
import type {
  ApiResponse,
  Company,
  CompanyVerificationStatus,
  PagedResponse,
  RecruiterProfile,
} from '../../types';

export interface CompanyPayload {
  name: string;
  industry?: string;
  companySize?: string;
  website?: string;
  headquarters?: string;
  description?: string;
  logoUrl?: string;
}

export const recruiterCompanyApi = {
  async getMyRecruiter(): Promise<RecruiterProfile> {
    const res = await apiClient.get<ApiResponse<RecruiterProfile>>('/recruiters/me');
    return res.data.data;
  },

  async updateMyRecruiter(payload: {
    fullName: string;
    jobTitle?: string;
    phone?: string;
    department?: string;
    companyId?: number;
  }): Promise<RecruiterProfile> {
    const res = await apiClient.put<ApiResponse<RecruiterProfile>>('/recruiters/me', payload);
    return res.data.data;
  },

  async associateCompany(companyId: number): Promise<RecruiterProfile> {
    const res = await apiClient.patch<ApiResponse<RecruiterProfile>>('/recruiters/me/company', {
      companyId,
    });
    return res.data.data;
  },

  async getMyCompanyRecruiters(): Promise<RecruiterProfile[]> {
    const res = await apiClient.get<ApiResponse<RecruiterProfile[]>>('/recruiters/company');
    return res.data.data;
  },

  async listCompanies(keyword?: string, verifiedOnly = false, page = 0, size = 20): Promise<PagedResponse<Company>> {
    const res = await apiClient.get<ApiResponse<PagedResponse<Company>>>('/companies', {
      params: { keyword: keyword || undefined, verifiedOnly, page, size },
    });
    return res.data.data;
  },

  async getMyCompany(): Promise<Company> {
    const res = await apiClient.get<ApiResponse<Company>>('/companies/my');
    return res.data.data;
  },

  async createCompany(payload: CompanyPayload): Promise<Company> {
    const res = await apiClient.post<ApiResponse<Company>>('/companies', payload);
    return res.data.data;
  },

  async updateCompany(id: number, payload: CompanyPayload): Promise<Company> {
    const res = await apiClient.put<ApiResponse<Company>>(`/companies/${id}`, payload);
    return res.data.data;
  },

  async updateCompanyLogo(id: number, logoUrl: string): Promise<Company> {
    const res = await apiClient.patch<ApiResponse<Company>>(`/companies/${id}/logo`, { logoUrl });
    return res.data.data;
  },

  async submitVerification(id: number): Promise<{
    companyId: number;
    companyName: string;
    verificationStatus: CompanyVerificationStatus;
    verifiedAt?: string | null;
  }> {
    const res = await apiClient.post(`/companies/${id}/verification-request`);
    return res.data.data;
  },
};
