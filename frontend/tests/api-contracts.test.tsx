import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import {
  apiData,
  ApiError,
  clearSession,
  getAccessToken,
  request,
  restoreSession,
  setSession,
} from '@/api/http';
import { authApi, queryString, reviewsApi, usersApi } from '@/api/services';
import { mergeCursorItems, validateReview, validBirthYear } from '@/api/policies';
import { selectedIds } from '@/api/adapters';
const envelope = (data: unknown, status = 200) =>
  new Response(
    JSON.stringify({ success: true, data, error: null, timestamp: '2026-10-12T05:00:00Z' }),
    { status, headers: { 'Content-Type': 'application/json' } },
  );
const unauthorized = () =>
  new Response(
    JSON.stringify({
      success: false,
      data: null,
      error: { code: 'UNAUTHORIZED', message: '다시 로그인해주세요.' },
    }),
    { status: 401 },
  );
beforeEach(() => {
  clearSession();
  vi.spyOn(globalThis, 'fetch');
});
afterEach(() => {
  vi.restoreAllMocks();
  clearSession();
});
describe('Latest API contracts', () => {
  it('ignores an old error body decoded after a new account session starts', async () => {
    setSession('account-a', true);
    let finish!: (data: unknown) => void;
    const response = new Response(null, { status: 500 });
    vi.spyOn(response, 'json').mockImplementation(
      () =>
        new Promise((resolve) => {
          finish = resolve;
        }),
    );
    vi.mocked(fetch).mockResolvedValueOnce(response);
    const pending = request('/users/me', { auth: 'required' }).catch((error: unknown) => error);
    while (!finish) await Promise.resolve();
    setSession('account-b', true);
    finish({
      success: false,
      data: null,
      error: { code: 'SERVER_ERROR', message: 'old account error' },
    });
    expect(await pending).toMatchObject({ name: 'AbortError' });
    expect(getAccessToken()).toBe('account-b');
  });
  it('does not restore an old token or replay a request after logout during refresh', async () => {
    setSession('expired-a', true);
    let finish!: (response: Response) => void;
    vi.mocked(fetch).mockImplementation(async (url) => {
      if (String(url).endsWith('/auth/reissue'))
        return new Promise((resolve) => {
          finish = resolve;
        });
      if (String(url).endsWith('/auth/logout')) return envelope(null);
      return unauthorized();
    });
    const pending = request('/reviews/9/like', { method: 'POST', auth: 'required' }).catch(
      (error: unknown) => error,
    );
    while (!finish) await Promise.resolve();
    await authApi.logout();
    finish(envelope({ accessToken: 'renewed-a' }));
    expect(await pending).toMatchObject({ name: 'AbortError' });
    expect(getAccessToken()).toBeNull();
    expect(
      vi.mocked(fetch).mock.calls.filter(([url]) => String(url).endsWith('/reviews/9/like')),
    ).toHaveLength(1);
  });
  it.each(['success', 'failure'])(
    'ignores a late refresh %s after another account logs in',
    async (outcome) => {
      setSession('expired-a', true);
      let finish!: (response: Response) => void;
      vi.mocked(fetch).mockImplementation(async (url) => {
        if (String(url).endsWith('/auth/reissue'))
          return new Promise((resolve) => {
            finish = resolve;
          });
        if (String(url).endsWith('/auth/login')) return envelope({ accessToken: 'account-b' });
        return unauthorized();
      });
      const pending = request('/users/me', { auth: 'required' }).catch((error: unknown) => error);
      while (!finish) await Promise.resolve();
      await authApi.login({ email: 'b@example.test', password: 'unused' });
      finish(outcome === 'success' ? envelope({ accessToken: 'old-a' }) : unauthorized());
      expect(await pending).toMatchObject({ name: 'AbortError' });
      expect(getAccessToken()).toBe('account-b');
    },
  );
  it('does not retry a late 401 from account A using account B credentials', async () => {
    setSession('account-a', true);
    let finish!: (response: Response) => void;
    vi.mocked(fetch).mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          finish = resolve;
        }),
    );
    const pending = request('/reviews/9/bookmark', { method: 'DELETE', auth: 'required' }).catch(
      (error: unknown) => error,
    );
    setSession('account-b', true);
    finish(unauthorized());
    expect(await pending).toMatchObject({ name: 'AbortError' });
    expect(fetch).toHaveBeenCalledTimes(1);
    expect(getAccessToken()).toBe('account-b');
  });
  it('does not let an obsolete restore failure clear a new login', async () => {
    let finish!: (response: Response) => void;
    vi.mocked(fetch).mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          finish = resolve;
        }),
    );
    const pending = restoreSession().catch((error: unknown) => error);
    setSession('account-b', true);
    finish(unauthorized());
    expect(await pending).toMatchObject({ name: 'AbortError' });
    expect(getAccessToken()).toBe('account-b');
  });
  it('distinguishes a 204 from an envelope containing data:null', async () => {
    const response = new Response(null, { status: 204 });
    const json = vi.spyOn(response, 'json');
    vi.mocked(fetch).mockResolvedValueOnce(response).mockResolvedValueOnce(envelope(null));
    expect(await request('/books/40/wish', { method: 'POST' })).toBeUndefined();
    expect(json).not.toHaveBeenCalled();
    expect(await apiData('/sentences/9', { method: 'DELETE' })).toBeNull();
  });
  it('keeps validation fields and backend messages on errors', async () => {
    vi.mocked(fetch).mockResolvedValue(
      new Response(
        JSON.stringify({
          success: false,
          data: null,
          error: {
            code: 'VALIDATION_ERROR',
            message: '필수 값을 확인해주세요.',
            fields: { title: '필수' },
          },
        }),
        { status: 400 },
      ),
    );
    await expect(request('/reviews')).rejects.toMatchObject({
      status: 400,
      code: 'VALIDATION_ERROR',
      fields: { title: '필수' },
    });
  });
  it('shares token refresh for concurrent expired requests and retries with the new token', async () => {
    setSession('expired', true);
    let reissues = 0;
    vi.mocked(fetch).mockImplementation(async (url, init) => {
      if (String(url).endsWith('/auth/reissue')) {
        reissues++;
        await Promise.resolve();
        return envelope({ accessToken: 'renewed' });
      }
      return new Headers(init?.headers).get('Authorization') === 'Bearer renewed'
        ? envelope({ ok: true })
        : unauthorized();
    });
    const values = await Promise.all([
      request('/users/me'),
      request('/users/me/goal'),
      request('/users/me/notification-settings'),
    ]);
    expect(values).toEqual([{ ok: true }, { ok: true }, { ok: true }]);
    expect(reissues).toBe(1);
    expect(getAccessToken()).toBe('renewed');
    expect(fetch).toHaveBeenCalledWith(
      '/api/v1/auth/reissue',
      expect.objectContaining({ credentials: 'include' }),
    );
  });
  it('does not invent a refresh cookie after signup and stops on a second 401', async () => {
    vi.mocked(fetch)
      .mockResolvedValueOnce(
        envelope({ accessToken: 'signup-token', userId: 8, nickname: '새독자' }),
      )
      .mockResolvedValueOnce(unauthorized());
    await authApi.signup({
      email: 'reader@example.com',
      password: 'Reader123!',
      nickname: '새독자',
      gender: 'NONE',
      birthYear: 2000,
      monthlyGoal: 3,
      genreIds: [101],
      emotionIds: [702],
    });
    await expect(usersApi.me()).rejects.toBeInstanceOf(ApiError);
    expect(vi.mocked(fetch).mock.calls.some(([url]) => String(url).endsWith('/auth/reissue'))).toBe(
      false,
    );
    expect(getAccessToken()).toBeNull();
    setSession('expired', true);
    vi.mocked(fetch)
      .mockResolvedValueOnce(unauthorized())
      .mockResolvedValueOnce(envelope({ accessToken: 'still-invalid' }))
      .mockResolvedValueOnce(unauthorized());
    await expect(usersApi.me()).rejects.toMatchObject({ status: 401 });
    expect(getAccessToken()).toBeNull();
  });
  it('allows an anonymous session restore to return false, but surfaces transport failures', async () => {
    vi.mocked(fetch)
      .mockResolvedValueOnce(unauthorized())
      .mockRejectedValueOnce(new TypeError('Failed to fetch'));
    expect(await restoreSession()).toBe(false);
    await expect(restoreSession()).rejects.toThrow('Failed to fetch');
  });
  it('uploads repeated files with a browser-generated multipart boundary', async () => {
    vi.mocked(fetch).mockResolvedValue(envelope({ images: [{ id: 90, imageUrl: '/image.png' }] }));
    await reviewsApi.upload([
      new File(['a'], 'one.png', { type: 'image/png' }),
      new File(['b'], 'two.png', { type: 'image/png' }),
    ]);
    const [, init] = vi.mocked(fetch).mock.calls[0];
    const body = init?.body as FormData;
    expect(body.getAll('files')).toHaveLength(2);
    expect(body.getAll('files[]')).toHaveLength(0);
    expect(new Headers(init?.headers).has('Content-Type')).toBe(false);
  });
  it('preserves opaque cursors and uses metadata IDs rather than display positions', () => {
    const cursor = 'eyJ0IjoiKysvPSJ9';
    const query = queryString({ genreIds: [101, 305], emotionIds: [702], cursor, page: 0 });
    const params = new URLSearchParams(query);
    expect(params.getAll('genreIds')).toEqual(['101', '305']);
    expect(params.get('cursor')).toBe(cursor);
    expect(params.get('page')).toBe('0');
    expect(selectedIds(['위로'], [{ id: 702, name: '위로' }])).toEqual([702]);
    expect(() => selectedIds(['감동'], [{ id: 702, name: '위로' }])).toThrow();
    expect(
      mergeCursorItems(
        [{ id: 1, value: 'old' }],
        [
          { id: 1, value: 'new' },
          { id: 2, value: 'other' },
        ],
      ),
    ).toEqual([
      { id: 1, value: 'new' },
      { id: 2, value: 'other' },
    ]);
  });
  it('allows incomplete drafts while requiring published fields and integer ratings', () => {
    const draft = {
      title: '',
      content: '',
      bookId: 0,
      rating: 0,
      emotions: [],
      tags: [],
      images: [],
    };
    expect(validateReview(draft, 'DRAFT')).toBeNull();
    expect(validateReview(draft, 'PUBLISHED')).not.toBeNull();
    expect(validateReview({ ...draft, rating: 5.5 }, 'DRAFT')).not.toBeNull();
    expect(validBirthYear(1927, 2026)).toBe(true);
    expect(validBirthYear(1926, 2026)).toBe(false);
  });
});
