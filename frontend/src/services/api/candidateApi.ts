import { apiClient } from './client';
import type {
  ApiResponse,
  CandidateProfile,
  CertificationItem,
  EducationItem,
  ExperienceItem,
  ProjectItem,
  SkillItem,
  SkillProficiency,
} from '../../types';

export const candidateApi = {
  async getMe(): Promise<CandidateProfile> {
    const res = await apiClient.get<ApiResponse<CandidateProfile>>('/candidates/me');
    return res.data.data;
  },

  async getById(id: number): Promise<CandidateProfile> {
    const res = await apiClient.get<ApiResponse<CandidateProfile>>(`/candidates/${id}`);
    return res.data.data;
  },

  async updateMe(payload: {
    fullName: string;
    phone?: string;
    location?: string;
    headline?: string;
    summary?: string;
    totalExperienceYears?: number;
    linkedinUrl?: string;
    githubUrl?: string;
    portfolioUrl?: string;
  }): Promise<CandidateProfile> {
    const res = await apiClient.put<ApiResponse<CandidateProfile>>('/candidates/me', payload);
    return res.data.data;
  },

  async addSkill(payload: {
    skillName: string;
    proficiencyLevel?: SkillProficiency;
    yearsOfExperience?: number;
  }): Promise<SkillItem> {
    const res = await apiClient.post<ApiResponse<SkillItem>>('/candidates/me/skills', payload);
    return res.data.data;
  },

  async removeSkill(skillId: number): Promise<void> {
    await apiClient.delete(`/candidates/me/skills/${skillId}`);
  },

  async addEducation(payload: Omit<EducationItem, 'id'>): Promise<EducationItem> {
    const res = await apiClient.post<ApiResponse<EducationItem>>('/candidates/me/education', payload);
    return res.data.data;
  },

  async deleteEducation(eduId: number): Promise<void> {
    await apiClient.delete(`/candidates/me/education/${eduId}`);
  },

  async addExperience(payload: Omit<ExperienceItem, 'id'>): Promise<ExperienceItem> {
    const res = await apiClient.post<ApiResponse<ExperienceItem>>('/candidates/me/experience', {
      companyName: payload.companyName,
      jobTitle: payload.jobTitle,
      location: payload.location,
      startDate: payload.startDate,
      endDate: payload.endDate,
      isCurrent: payload.current,
      description: payload.description,
    });
    return res.data.data;
  },

  async deleteExperience(expId: number): Promise<void> {
    await apiClient.delete(`/candidates/me/experience/${expId}`);
  },

  async addProject(payload: Omit<ProjectItem, 'id'>): Promise<ProjectItem> {
    const res = await apiClient.post<ApiResponse<ProjectItem>>('/candidates/me/projects', payload);
    return res.data.data;
  },

  async deleteProject(projectId: number): Promise<void> {
    await apiClient.delete(`/candidates/me/projects/${projectId}`);
  },

  async addCertification(payload: Omit<CertificationItem, 'id'>): Promise<CertificationItem> {
    const res = await apiClient.post<ApiResponse<CertificationItem>>(
      '/candidates/me/certifications',
      payload,
    );
    return res.data.data;
  },

  async deleteCertification(certId: number): Promise<void> {
    await apiClient.delete(`/candidates/me/certifications/${certId}`);
  },
};
