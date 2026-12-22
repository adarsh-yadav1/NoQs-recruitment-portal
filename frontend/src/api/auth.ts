import { api } from './client';
import {
  normalizeRole,
  type AuthUser,
  type LoginRequest,
  type LoginResponse,
  type RegisterRequest,
  type RegisterResponse,
} from '../types/api';

function normalizeUser(user: AuthUser & { role: string }): AuthUser {
  return { ...user, role: normalizeRole(user.role) };
}

export async function login(payload: LoginRequest): Promise<LoginResponse> {
  const res = await api<LoginResponse>('/auth/login', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
  return { ...res, user: normalizeUser(res.user) };
}

export function register(payload: RegisterRequest): Promise<RegisterResponse> {
  return api<RegisterResponse>('/auth/register', {
    method: 'POST',
    body: JSON.stringify(payload),
  });
}

export function forgotPassword(email: string): Promise<void> {
  return api<void>('/auth/forgot-password', {
    method: 'POST',
    body: JSON.stringify({ email }),
  });
}

export function logout(token: string): Promise<void> {
  return api<void>('/auth/logout', { method: 'POST' }, token);
}

export async function getMe(token: string): Promise<AuthUser> {
  const user = await api<AuthUser & { role: string }>('/auth/me', {}, token);
  return normalizeUser(user);
}
