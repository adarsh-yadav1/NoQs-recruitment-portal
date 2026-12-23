import { api } from './client';
import type {
  AnalyticsBucket,
  AnalyticsFilter,
  InterviewAnalyticsResponse,
  OverviewResponse,
} from '../types/api';

function buildFilterParams(filter: AnalyticsFilter): URLSearchParams {
  const params = new URLSearchParams();
  if (filter.from) params.set('from', filter.from);
  if (filter.to) params.set('to', filter.to);
  if (filter.jobId) params.set('jobId', filter.jobId);
  if (filter.type) params.set('type', filter.type);
  if (filter.status) params.set('status', filter.status);
  return params;
}

export function getAnalyticsOverview(
  filter: AnalyticsFilter,
  token: string,
): Promise<OverviewResponse> {
  const qs = buildFilterParams(filter).toString();
  return api<OverviewResponse>(`/analytics/overview${qs ? `?${qs}` : ''}`, {}, token);
}

export function getApplicationAnalytics(
  filter: AnalyticsFilter,
  groupBy: 'day' | 'job' | 'status',
  token: string,
): Promise<AnalyticsBucket[]> {
  const params = buildFilterParams(filter);
  params.set('groupBy', groupBy);
  return api<AnalyticsBucket[]>(`/analytics/applications?${params.toString()}`, {}, token);
}

export function getInterviewAnalytics(
  filter: AnalyticsFilter,
  token: string,
): Promise<InterviewAnalyticsResponse> {
  const qs = buildFilterParams(filter).toString();
  return api<InterviewAnalyticsResponse>(`/analytics/interviews${qs ? `?${qs}` : ''}`, {}, token);
}
