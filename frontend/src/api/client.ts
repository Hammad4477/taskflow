import type { Board, BoardStats, Session, Task, TaskInput, TaskStatus } from '../types';

export class ApiError extends Error {
  constructor(public status: number, message: string) {
    super(message);
  }
}

const SESSION_KEY = 'taskflow.session';

export function loadSession(): Session | null {
  const raw = localStorage.getItem(SESSION_KEY);
  return raw ? (JSON.parse(raw) as Session) : null;
}

export function saveSession(session: Session | null) {
  if (session) localStorage.setItem(SESSION_KEY, JSON.stringify(session));
  else localStorage.removeItem(SESSION_KEY);
}

/** Small fetch wrapper: adds the JWT, parses JSON and turns RFC 7807 errors into ApiError. */
async function request<T>(path: string, options: RequestInit = {}): Promise<T> {
  const session = loadSession();
  const headers = new Headers(options.headers);
  if (options.body) headers.set('Content-Type', 'application/json');
  if (session) headers.set('Authorization', `Bearer ${session.token}`);

  const response = await fetch(path, { ...options, headers });
  if (response.status === 401 && session) {
    saveSession(null);
    window.dispatchEvent(new Event('taskflow:logout'));
  }
  if (!response.ok) {
    const problem = await response.json().catch(() => null);
    const fieldErrors = problem?.errors ? Object.values(problem.errors).join(', ') : null;
    throw new ApiError(response.status, fieldErrors || problem?.detail || response.statusText);
  }
  return response.status === 204 ? (undefined as T) : ((await response.json()) as T);
}

const body = (data: unknown) => JSON.stringify(data);

export const api = {
  login: (email: string, password: string) =>
    request<{ accessToken: string; displayName: string }>('/api/auth/login', {
      method: 'POST',
      body: body({ email, password }),
    }),
  register: (email: string, password: string, displayName: string) =>
    request<{ accessToken: string; displayName: string }>('/api/auth/register', {
      method: 'POST',
      body: body({ email, password, displayName }),
    }),

  boards: () => request<Board[]>('/api/boards'),
  createBoard: (name: string) => request<Board>('/api/boards', { method: 'POST', body: body({ name }) }),
  deleteBoard: (id: number) => request<void>(`/api/boards/${id}`, { method: 'DELETE' }),

  tasks: (boardId: number, q?: string) =>
    request<Task[]>(`/api/boards/${boardId}/tasks${q ? `?q=${encodeURIComponent(q)}` : ''}`),
  stats: (boardId: number) => request<BoardStats>(`/api/boards/${boardId}/stats`),
  addTask: (boardId: number, input: TaskInput) =>
    request<Task>(`/api/boards/${boardId}/tasks`, { method: 'POST', body: body(input) }),
  editTask: (id: number, input: TaskInput) =>
    request<Task>(`/api/tasks/${id}`, { method: 'PUT', body: body(input) }),
  moveTask: (id: number, status: TaskStatus, position: number) =>
    request<Task>(`/api/tasks/${id}/move`, { method: 'PATCH', body: body({ status, position }) }),
  deleteTask: (id: number) => request<void>(`/api/tasks/${id}`, { method: 'DELETE' }),
};
