export type Role = 'HR' | 'INT' | 'CAN';

export type JobType = 'INTERNSHIP' | 'FULL_TIME';
export type JobStatus = 'DRAFT' | 'OPEN' | 'CLOSED' | 'ARCHIVED';

export type ApplicationStatus =
  | 'APPLIED'
  | 'UNDER_REVIEW'
  | 'SHORTLISTED'
  | 'REJECTED'
  | 'INTERVIEW_SCHEDULED'
  | 'SELECTED'
  | 'WITHDRAWN';

export interface PageResponse<T> {
  items: T[];
  page: number;
  size: number;
  total: number;
}

export interface ApiError {
  status: number;
  code?: string;
  title?: string;
  message?: string;
  errors?: Array<{ field: string; message: string }>;
}

export interface UserProfile {
  phone?: string;
  linkedinUrl?: string;
  portfolioUrl?: string;
  designation?: string;
  expertise?: string[];
}

export interface AuthUser {
  id: string;
  name: string;
  email?: string;
  role: Role;
  profile?: UserProfile;
}

export interface LoginResponse {
  accessToken: string;
  expiresIn: number;
  user: AuthUser;
}

export interface RegisterRequest {
  name: string;
  email: string;
  password: string;
}

export interface RegisterResponse {
  id: string;
  email: string;
}

export interface LoginRequest {
  email: string;
  password: string;
}

export interface Job {
  id: string;
  title: string;
  description: string;
  department: string;
  requiredSkills: string[];
  experience: string;
  education: string;
  type: JobType;
  openings: number;
  deadline: string;
  status: JobStatus;
}

export interface JobQuery {
  title?: string;
  department?: string;
  type?: JobType | '';
  status?: JobStatus | '';
  page?: number;
  size?: number;
}

export function normalizeRole(raw?: string | null): Role {
  const value = (raw ?? '').trim().toUpperCase().replace(/^ROLE_/, '');
  if (value === 'ADMIN' || value === 'HR') return 'HR';
  if (value === 'INTERVIEWER' || value === 'INT') return 'INT';
  if (value === 'CANDIDATE' || value === 'CAN') return 'CAN';
  throw new Error(`Unsupported user role: ${raw ?? 'empty'}`);
}
