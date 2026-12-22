import { api } from './client';
import type { Job, JobQuery, PageResponse } from '../types/api';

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
