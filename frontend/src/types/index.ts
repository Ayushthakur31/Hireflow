export type Role = 'ADMIN' | 'RECRUITER' | 'CANDIDATE';
export type AccountStatus = 'ACTIVE' | 'SUSPENDED' | 'PENDING';
export type CompanyVerificationStatus = 'PENDING' | 'VERIFIED' | 'REJECTED';
export type EmploymentType = 'FULL_TIME' | 'PART_TIME' | 'CONTRACT' | 'INTERNSHIP';
export type WorkMode = 'ONSITE' | 'REMOTE' | 'HYBRID';
export type JobStatus = 'DRAFT' | 'OPEN' | 'PAUSED' | 'CLOSED' | 'ARCHIVED';
export type ApplicationStatus =
  | 'APPLIED'
  | 'UNDER_REVIEW'
  | 'SHORTLISTED'
  | 'INTERVIEW_SCHEDULED'
  | 'SELECTED'
  | 'REJECTED'
  | 'WITHDRAWN';
export type InterviewType = 'TECHNICAL' | 'HR' | 'MANAGERIAL' | 'ONLINE' | 'OFFLINE';
export type InterviewStatus = 'SCHEDULED' | 'RESCHEDULED' | 'COMPLETED' | 'CANCELLED';
export type Recommendation = 'STRONG_HIRE' | 'HIRE' | 'HOLD' | 'NO_HIRE';
export type SkillProficiency = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED' | 'EXPERT';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  timestamp: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface ApiErrorResponse {
  success: false;
  status: number;
  error: string;
  message: string;
  path?: string;
  validationErrors?: Record<string, string>;
  timestamp?: string;
}

export interface UserSummary {
  id: number;
  email: string;
  fullName: string;
  role: Role;
  accountStatus: AccountStatus;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserSummary;
}

export interface SkillItem {
  id: number;
  skillName: string;
  proficiencyLevel: SkillProficiency;
  yearsOfExperience?: number | null;
}

export interface EducationItem {
  id: number;
  institution: string;
  degree: string;
  fieldOfStudy?: string | null;
  startYear?: number | null;
  endYear?: number | null;
  grade?: string | null;
  description?: string | null;
}

export interface ExperienceItem {
  id: number;
  companyName: string;
  jobTitle: string;
  location?: string | null;
  startDate: string;
  endDate?: string | null;
  current: boolean;
  description?: string | null;
}

export interface ProjectItem {
  id: number;
  title: string;
  techStack?: string | null;
  description?: string | null;
  projectUrl?: string | null;
  startDate?: string | null;
  endDate?: string | null;
}

export interface CertificationItem {
  id: number;
  name: string;
  issuingOrganization: string;
  issueDate?: string | null;
  expiryDate?: string | null;
  credentialId?: string | null;
  credentialUrl?: string | null;
}

export interface CandidateProfile {
  id: number;
  userId: number;
  fullName: string;
  email: string;
  phone?: string | null;
  location?: string | null;
  headline?: string | null;
  summary?: string | null;
  totalExperienceYears: number;
  linkedinUrl?: string | null;
  githubUrl?: string | null;
  portfolioUrl?: string | null;
  activeResumeId?: number | null;
  createdAt: string;
  updatedAt: string;
  skills: SkillItem[];
  education: EducationItem[];
  experience: ExperienceItem[];
  projects: ProjectItem[];
  certifications: CertificationItem[];
}

export interface Company {
  id: number;
  name: string;
  slug: string;
  industry?: string | null;
  companySize?: string | null;
  website?: string | null;
  headquarters?: string | null;
  description?: string | null;
  logoUrl?: string | null;
  verificationStatus: CompanyVerificationStatus;
  verifiedAt?: string | null;
  createdAt: string;
}

export interface RecruiterProfile {
  id: number;
  userId: number;
  fullName: string;
  email: string;
  jobTitle?: string | null;
  phone?: string | null;
  department?: string | null;
  primaryContact: boolean;
  company: Company | null;
  createdAt: string;
  updatedAt: string;
}

export interface Job {
  id: number;
  companyId: number;
  companyName: string;
  companyLogoUrl?: string | null;
  companyVerified: boolean;
  recruiterId: number;
  recruiterName: string;
  title: string;
  description: string;
  responsibilities?: string | null;
  qualifications?: string | null;
  requiredSkills: string[];
  preferredSkills: string[];
  minExperienceYears: number;
  maxExperienceYears?: number | null;
  employmentType: EmploymentType;
  workMode: WorkMode;
  location: string;
  salaryMin?: number | null;
  salaryMax?: number | null;
  salaryCurrency?: string | null;
  openingsCount: number;
  applicationDeadline?: string | null;
  status: JobStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ApplicationStatusHistoryItem {
  id: number;
  fromStatus?: ApplicationStatus | null;
  toStatus: ApplicationStatus;
  changedByUserId: number;
  changedByName: string;
  changedByRole: Role;
  remarks?: string | null;
  changedAt: string;
}

export interface ApplicationItem {
  id: number;
  jobId: number;
  jobTitle: string;
  companyId: number;
  companyName: string;
  jobLocation: string;
  candidateId: number;
  candidateName: string;
  candidateEmail: string;
  candidateHeadline?: string | null;
  candidateExperienceYears?: number | null;
  resumeId?: number | null;
  coverLetter?: string | null;
  status: ApplicationStatus;
  internalNotes?: string | null;
  appliedAt: string;
  updatedAt: string;
  history?: ApplicationStatusHistoryItem[] | null;
}

export interface ResumeItem {
  id: number;
  candidateId: number;
  originalFilename: string;
  contentType: string;
  fileSizeBytes: number;
  checksumSha256: string;
  active: boolean;
  uploadedAt: string;
  updatedAt: string;
}

export interface InterviewItem {
  id: number;
  applicationId: number;
  jobId: number;
  jobTitle: string;
  companyId: number;
  companyName: string;
  candidateId: number;
  candidateName: string;
  candidateEmail: string;
  title: string;
  interviewType: InterviewType;
  scheduledAt: string;
  durationMinutes: number;
  meetingLink?: string | null;
  locationDetails?: string | null;
  interviewerName: string;
  interviewerEmail?: string | null;
  status: InterviewStatus;
  notes?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface InterviewFeedbackItem {
  id: number;
  interviewId: number;
  submittedByUserId: number;
  submittedByName: string;
  technicalScore: number;
  communicationScore: number;
  problemSolvingScore: number;
  overallRating: number;
  recommendation: Recommendation;
  comments?: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface NotificationItem {
  id: number;
  type: string;
  title: string;
  message: string;
  referenceType?: string | null;
  referenceId?: number | null;
  read: boolean;
  readAt?: string | null;
  emailDispatched: boolean;
  createdAt: string;
}

export interface DailyCount {
  date: string;
  count: number;
}

export interface CandidateAnalytics {
  totalApplications: number;
  underReviewApplications: number;
  shortlistedApplications: number;
  interviewScheduledApplications: number;
  selectedApplications: number;
  rejectedApplications: number;
  upcomingInterviews: number;
  applicationsByStatus: Record<string, number>;
  applicationActivity: DailyCount[];
}

export interface RecruiterAnalytics {
  companyId?: number | null;
  companyName?: string | null;
  totalJobs: number;
  activeJobs: number;
  closedJobs: number;
  totalApplications: number;
  shortlistedCandidates: number;
  interviewsScheduled: number;
  upcomingInterviews: number;
  selectedCandidates: number;
  shortlistRatePercent: number;
  interviewRatePercent: number;
  offerRatePercent: number;
  applicationsByStatus: Record<string, number>;
  jobStats: {
    jobId: number;
    jobTitle: string;
    status: JobStatus;
    totalApplications: number;
    shortlistedCount: number;
    interviewCount: number;
    selectedCount: number;
  }[];
}

export interface AdminAnalytics {
  totalUsers: number;
  totalCandidates: number;
  totalRecruiters: number;
  totalAdmins: number;
  totalCompanies: number;
  verifiedCompanies: number;
  pendingCompanyVerifications: number;
  rejectedCompanies: number;
  totalJobs: number;
  activeJobs: number;
  totalApplications: number;
  applicationsByStatus: Record<string, number>;
  userRegistrationTrends: DailyCount[];
  recruitmentActivityTrends: DailyCount[];
}

export interface AdminAuditLogItem {
  id: number;
  adminUserId: number;
  adminEmail: string;
  action: string;
  targetType: string;
  targetId: number;
  remarks?: string | null;
  createdAt: string;
}

export interface AdminDashboard {
  analytics: AdminAnalytics;
  recentAuditLogs: AdminAuditLogItem[];
}

export interface AiCapabilities {
  aiEnabled: boolean;
  externalLlmConfigured: boolean;
  activeProvider: string;
  activeModel: string;
  advisoryOnly: boolean;
  protectedAttributesExcluded: boolean;
  features: string[];
  springAiReadyNote: string;
}

export interface ParsedResume {
  name?: string | null;
  email?: string | null;
  phone?: string | null;
  skills: string[];
  education: string[];
  experience: string[];
  projects: string[];
  certifications: string[];
  reviewRequired: boolean;
  aiGenerated: boolean;
  provider: string;
  note: string;
}

export interface ResumeMatchResult {
  jobId: number;
  jobTitle: string;
  candidateId: number;
  overallMatchScore: number;
  matchingSkills: string[];
  missingSkills: string[];
  candidateExperienceYears: number;
  requiredExperienceYears: number;
  matchExplanation: string;
  improvementSuggestions: string[];
  advisoryOnly: boolean;
  disclaimer: string;
  aiGenerated: boolean;
  provider: string;
}

export interface CandidateRanking {
  jobId: number;
  jobTitle: string;
  advisoryOnly: boolean;
  protectedAttributesExcluded: boolean;
  disclaimer: string;
  aiGenerated: boolean;
  provider: string;
  rankedCandidates: {
    rank: number;
    applicationId: number;
    candidateId: number;
    candidateName: string;
    headline?: string | null;
    matchScore: number;
    matchingSkills: string[];
    missingSkills: string[];
    relevantExperienceYears?: number | null;
    applicationStatus: ApplicationStatus;
    explanation: string;
  }[];
}

export interface GeneratedJobDescription {
  jobTitle: string;
  overview: string;
  responsibilities: string[];
  requiredQualifications: string[];
  preferredQualifications: string[];
  skills: string[];
  editableBeforePublish: boolean;
  aiGenerated: boolean;
  provider: string;
  model: string;
  fallbackReason?: string | null;
}

export interface GeneratedInterviewQuestions {
  jobId: number;
  jobTitle: string;
  candidateId?: number | null;
  technicalQuestions: string[];
  behavioralQuestions: string[];
  problemSolvingQuestions: string[];
  situationalQuestions: string[];
  aiGenerated: boolean;
  provider: string;
  model: string;
  fallbackReason?: string | null;
}
