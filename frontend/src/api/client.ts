import { handleMockRequest } from '../mocks/mockApi';

export const USE_MOCKS = import.meta.env.VITE_USE_MOCKS !== 'false';

export async function api<T>(path: string, init: RequestInit = {}, token?: string): Promise<T> {
  if (USE_MOCKS) {
    return handleMockRequest<T>(path, init, token);
  }

  const headers = new Headers(init.headers);
  if (token) headers.set('Authorization', `Bearer ${token}`);
  if (typeof init.body === 'string') headers.set('Content-Type', 'application/json');
  const res = await fetch(`/api${path}`, { ...init, headers });
  if (!res.ok) throw await res.json().catch(() => ({ status: res.status }));
  return (res.status === 204 ? undefined : await res.json()) as T;
}
