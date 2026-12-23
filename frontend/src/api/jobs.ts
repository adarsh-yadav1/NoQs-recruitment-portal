import { api } from './client';
import type { Job, JobPayload, JobQuery, PageResponse } from '../types/api';

export function listJobs(query: JobQuery = {}, token?: string): Promise<PageResponse<Job>> {
  const params = new URLSearchParams();
  if (query.title?.trim()) params.set('title', query.title.trim());
  if (query.department?.trim()) params.set('department', query.department.trim());
  if (query.type) params.set('type', query.type);
  if (query.status) params.set('status', query.status);
  if (query.page !== undefined) params.set('page', String(query.page));
  if (query.size !== undefined) params.set('size', String(query.size));

  const qs = params.toString();
  return api<PageResponse<Job>>(`/jobs${qs ? `?${qs}` : ''}`, {}, token);
}

export function getJob(id: string, token?: string): Promise<Job> {
  return api<Job>(`/jobs/${id}`, {}, token);
}

export function createJob(payload: JobPayload, token: string): Promise<Job> {
  return api<Job>('/jobs', { method: 'POST', body: JSON.stringify(payload) }, token);
}

export function updateJob(id: string, payload: JobPayload, token: string): Promise<Job> {
  return api<Job>(`/jobs/${id}`, { method: 'PUT', body: JSON.stringify(payload) }, token);
}

export function archiveJob(id: string, token: string): Promise<void> {
  return api<void>(`/jobs/${id}`, { method: 'DELETE' }, token);
}
