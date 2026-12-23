import type { ApiError } from '../types/api';

export function formatErrorMessage(err: unknown, fallback = 'Something went wrong'): string {
  if (typeof err === 'object' && err !== null) {
    const apiErr = err as Partial<ApiError>;
    if (apiErr.errors && apiErr.errors.length > 0) {
      return apiErr.errors.map((e) => `${e.field}: ${e.message}`).join(', ');
    }
    if (apiErr.title) return apiErr.title;
    if (apiErr.message) return apiErr.message;
  }
  if (err instanceof Error && err.message) return err.message;
  return fallback;
}

export function formatDate(isoDate: string): string {
  if (!isoDate) return '—';
  const parsed = new Date(isoDate);
  if (Number.isNaN(parsed.getTime())) return isoDate;
  return parsed.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
}

export function formatDateTime(isoDate: string): string {
  if (!isoDate) return '—';
  const parsed = new Date(isoDate);
  if (Number.isNaN(parsed.getTime())) return isoDate;
  return parsed.toLocaleString(undefined, {
    day: 'numeric',
    month: 'short',
    hour: '2-digit',
    minute: '2-digit',
  });
}

export function formatTime(isoDate: string): string {
  const parsed = new Date(isoDate);
  if (Number.isNaN(parsed.getTime())) return isoDate;
  return parsed.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' });
}

export function formatJobType(type: string): string {
  return type === 'FULL_TIME' ? 'Full-Time' : 'Internship';
}

export function isWithin24Hours(isoDate: string): boolean {
  const diff = new Date(isoDate).getTime() - Date.now();
  return diff < 24 * 3600_000;
}
