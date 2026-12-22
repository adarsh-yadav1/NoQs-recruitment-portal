import { MOCK_ACCOUNTS, MOCK_JOBS, type MockAccount } from './data';
import type {
  ApiError,
  AuthUser,
  Job,
  LoginRequest,
  LoginResponse,
  PageResponse,
  RegisterRequest,
  RegisterResponse,
} from '../types/api';

const STORAGE_ACCOUNTS_KEY = 'hireflow_mock_accounts';

function loadAccounts(): MockAccount[] {
  try {
    const raw = localStorage.getItem(STORAGE_ACCOUNTS_KEY);
    if (!raw) return [...MOCK_ACCOUNTS];
    const parsed = JSON.parse(raw) as MockAccount[];
    return parsed.length > 0 ? parsed : [...MOCK_ACCOUNTS];
  } catch {
    return [...MOCK_ACCOUNTS];
  }
}

function saveAccounts(accounts: MockAccount[]) {
  localStorage.setItem(STORAGE_ACCOUNTS_KEY, JSON.stringify(accounts));
}

function toPublicUser(account: MockAccount): AuthUser {
  const { password: _password, ...user } = account;
  return user;
}

function throwApiError(status: number, code: string, title: string): never {
  const err: ApiError = { status, code, title, message: title };
  throw err;
}

function delay(ms = 180) {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function userFromToken(token?: string): MockAccount {
  if (!token || !token.startsWith('mock-token:')) {
    throwApiError(401, 'UNAUTHENTICATED', 'Authentication required');
  }
  const id = token.replace('mock-token:', '');
  const account = loadAccounts().find((a) => a.id === id);
  if (!account) {
    throwApiError(401, 'UNAUTHENTICATED', 'Invalid session');
  }
  return account;
}

export async function handleMockRequest<T>(
  path: string,
  init: RequestInit = {},
  token?: string,
): Promise<T> {
  await delay();
  const method = (init.method ?? 'GET').toUpperCase();
  const [pathname, queryString = ''] = path.split('?');
  const params = new URLSearchParams(queryString);
  const body =
    typeof init.body === 'string' && init.body.length > 0
      ? (JSON.parse(init.body) as Record<string, unknown>)
      : undefined;

  if (pathname === '/auth/login' && method === 'POST') {
    const payload = body as unknown as LoginRequest;
    const email = (payload?.email ?? '').trim().toLowerCase();
    const account = loadAccounts().find(
      (a) => a.email?.toLowerCase() === email && a.password === payload?.password,
    );
    if (!account) {
      throwApiError(401, 'BAD_CREDENTIALS', 'Invalid email or password');
    }
    const res: LoginResponse = {
      accessToken: `mock-token:${account.id}`,
      expiresIn: 3600,
      user: toPublicUser(account),
    };
    return res as T;
  }

  if (pathname === '/auth/register' && method === 'POST') {
    const payload = body as unknown as RegisterRequest;
    const name = (payload?.name ?? '').trim();
    const email = (payload?.email ?? '').trim().toLowerCase();
    const password = payload?.password ?? '';

    if (!name || !email || password.length < 6) {
      throwApiError(
        400,
        'VALIDATION_FAILED',
        'Name, valid email, and password (min 6 chars) are required',
      );
    }

    const accounts = loadAccounts();
    if (accounts.some((a) => a.email?.toLowerCase() === email)) {
      throwApiError(409, 'EMAIL_TAKEN', 'An account with this email already exists');
    }

    const created: MockAccount = {
      id: crypto.randomUUID(),
      name,
      email,
      password,
      role: 'CAN',
      profile: {},
    };
    saveAccounts([...accounts, created]);
    const res: RegisterResponse = { id: created.id, email: created.email! };
    return res as T;
  }

  if (pathname === '/auth/forgot-password' && method === 'POST') {
    return undefined as T;
  }

  if (pathname === '/auth/logout' && method === 'POST') {
    return undefined as T;
  }

  if (pathname === '/auth/me' && method === 'GET') {
    return toPublicUser(userFromToken(token)) as T;
  }

  if (pathname === '/jobs' && method === 'GET') {
    const title = (params.get('title') ?? '').trim().toLowerCase();
    const department = (params.get('department') ?? '').trim().toLowerCase();
    const type = (params.get('type') ?? '').trim().toUpperCase();
    const status = (params.get('status') ?? '').trim().toUpperCase();
    const page = Number(params.get('page') ?? '0');
    const size = Number(params.get('size') ?? '20');

    const filtered = MOCK_JOBS.filter((job) => {
      if (title) {
        const hay = `${job.title} ${job.description} ${job.requiredSkills.join(' ')}`.toLowerCase();
        if (!hay.includes(title)) return false;
      }
      if (department && job.department.toLowerCase() !== department) return false;
      if (type && job.type !== type) return false;
      if (status) {
        if (job.status !== status) return false;
      } else if (job.status === 'ARCHIVED') {
        return false;
      }
      return true;
    });

    const start = page * size;
    const res: PageResponse<Job> = {
      items: filtered.slice(start, start + size),
      page,
      size,
      total: filtered.length,
    };
    return res as T;
  }

  if (pathname.startsWith('/jobs/') && method === 'GET') {
    const id = pathname.slice('/jobs/'.length);
    const job = MOCK_JOBS.find((j) => j.id === id);
    if (!job) {
      throwApiError(404, 'NOT_FOUND', 'Job not found');
    }
    return job as T;
  }

  throwApiError(404, 'NOT_FOUND', `No mock handler for ${method} ${pathname}`);
}
