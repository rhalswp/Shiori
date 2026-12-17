import { clearReports } from './reportCache';
import { API_BASE_PATH } from '../../backend.config';
import type { TokenReissueResponse } from './contracts';

const baseUrl = (import.meta.env.VITE_API_BASE_URL || API_BASE_PATH).replace(/\/+$/, '');
let token: string | null = null;
let canRefresh = false;
let sessionVersion = 0;
let refreshFlight: { version: number; control: AbortController; promise: Promise<void> } | null =
  null;
export const API_MODE = import.meta.env.VITE_DATA_MODE !== 'demo';

export interface ApiEnvelope<T> {
  success: boolean;
  data: T;
  error: { code: string; message: string; fields?: Record<string, string> } | null;
  timestamp: string;
}
export class ApiError extends Error {
  constructor(
    public readonly status: number,
    public readonly code: string,
    message: string,
    public readonly fields: Record<string, string> = {},
  ) {
    super(message);
    this.name = 'ApiError';
  }
}
export function setSession(accessToken: string, refreshCookieAvailable: boolean) {
  invalidateSession();
  token = accessToken;
  canRefresh = refreshCookieAvailable;
  window.dispatchEvent(new Event('shiori:session-changed'));
}
export function clearSession() {
  invalidateSession();
  token = null;
  canRefresh = false;
  window.dispatchEvent(new Event('shiori:session-changed'));
}
export function getAccessToken() {
  return token;
}
export function getSessionVersion() {
  return sessionVersion;
}
function staleSession() {
  return new DOMException('Session changed', 'AbortError');
}
function invalidateSession() {
  sessionVersion++;
  clearReports();
  refreshFlight?.control.abort();
  refreshFlight = null;
}
export type RequestOptions = Omit<RequestInit, 'body'> & {
  body?: unknown;
  auth?: 'none' | 'optional' | 'required';
  noRefresh?: boolean;
};

async function decode<T>(response: Response): Promise<T | undefined> {
  // A 204 is not an envelope with data:null, and must never be JSON-parsed.
  if (response.status === 204) return undefined;
  let envelope: ApiEnvelope<T>;
  try {
    envelope = await response.json();
  } catch {
    throw new ApiError(response.status, 'INVALID_RESPONSE', '서버 응답 형식을 확인해주세요.');
  }
  if (!response.ok || envelope.success === false) {
    throw new ApiError(
      response.status,
      envelope.error?.code || 'HTTP_ERROR',
      envelope.error?.message || '요청을 처리하지 못했어요.',
      envelope.error?.fields,
    );
  }
  if (envelope.success !== true || !Object.hasOwn(envelope, 'data')) {
    throw new ApiError(response.status, 'INVALID_RESPONSE', '서버 응답 형식을 확인해주세요.');
  }
  return envelope.data;
}
async function refresh(): Promise<void> {
  if (!refreshFlight || refreshFlight.version !== sessionVersion) {
    const version = sessionVersion;
    const control = new AbortController();
    const promise = (async () => {
      const response = await fetch(baseUrl + '/auth/reissue', {
        method: 'POST',
        credentials: 'include',
        headers: { Accept: 'application/json' },
        signal: control.signal,
      });
      const result = await decode<TokenReissueResponse>(response);
      if (version !== sessionVersion || control.signal.aborted) throw staleSession();
      if (!result?.accessToken) throw new ApiError(401, 'UNAUTHORIZED', '다시 로그인해주세요.');
      token = result.accessToken;
      canRefresh = true;
    })().finally(() => {
      if (refreshFlight?.promise === promise) refreshFlight = null;
    });
    refreshFlight = { version, control, promise };
  }
  return refreshFlight.promise;
}
export async function restoreSession(): Promise<boolean> {
  const version = sessionVersion;
  try {
    await refresh();
    return true;
  } catch (error) {
    if (version !== sessionVersion) throw staleSession();
    clearSession();
    if (error instanceof ApiError && error.status === 401) return false;
    throw error;
  }
}
export async function request<T>(
  path: string,
  options: RequestOptions = {},
): Promise<T | undefined> {
  if (!path.startsWith('/') || path.startsWith('//') || path.includes('\\'))
    throw new Error('Use a relative API path.');
  const { body, auth = 'optional', noRefresh = false, ...init } = options;
  let version = sessionVersion;
  const checkSession = () => {
    if (auth !== 'none' && version !== sessionVersion) throw staleSession();
  };
  const send = () => {
    const headers = new Headers(init.headers);
    headers.set('Accept', 'application/json');
    headers.delete('Authorization');
    if (auth !== 'none' && token) headers.set('Authorization', 'Bearer ' + token);
    const form = body instanceof FormData;
    if (body !== undefined && !form) headers.set('Content-Type', 'application/json');
    if (form) headers.delete('Content-Type');
    return fetch(baseUrl + path, {
      ...init,
      credentials: 'include',
      headers,
      body: body === undefined ? undefined : form ? body : JSON.stringify(body),
    });
  };
  const sentToken = token;
  let response = await send();
  checkSession();
  if (response.status === 401 && auth !== 'none' && !noRefresh) {
    if (token && token !== sentToken) {
      response = await send();
    } else if (canRefresh) {
      try {
        await refresh();
      } catch (error) {
        checkSession();
        clearSession();
        version = sessionVersion;
        window.dispatchEvent(new Event('shiori:session-expired'));
        if (auth === 'required') throw error;
      }
      checkSession();
      if (init.signal?.aborted) throw new DOMException('Request aborted', 'AbortError');
      response = await send();
    } else if (token) {
      clearSession();
      version = sessionVersion;
      window.dispatchEvent(new Event('shiori:session-expired'));
      if (auth === 'optional') response = await send();
    }
  }
  checkSession();
  if (response.status === 401 && auth !== 'none' && token) {
    clearSession();
    version = sessionVersion;
    window.dispatchEvent(new Event('shiori:session-expired'));
  }
  try {
    const result = await decode<T>(response);
    checkSession();
    return result;
  } catch (error) {
    checkSession();
    throw error;
  }
}
/** Envelope data may itself be null, but a non-204 endpoint requires an envelope body. */
export async function apiData<T>(path: string, options?: RequestOptions): Promise<T> {
  const result = await request<T>(path, options);
  if (result === undefined)
    throw new ApiError(204, 'INVALID_RESPONSE', '예상하지 않은 빈 응답입니다.');
  return result;
}
export function errorMessage(error: unknown): string {
  if (error instanceof Error) return error.message;
  return '요청을 처리하지 못했어요.';
}
