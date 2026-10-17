import { act, cleanup, render, renderHook, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
vi.mock('@/api/http', async (original) => ({
  ...(await original<typeof import('@/api/http')>()),
  API_MODE: true,
}));
import { clearSession } from '@/api/http';
import { useAppController } from '@/state/useAppController';
import { AppContext, BLANK } from '@/state/AppContext';
import { Editor } from '@/pages/ReviewEditorPage';
import { LanguageProvider } from '@/i18n/LanguageProvider';
const envelope = (data: unknown) =>
  new Response(JSON.stringify({ success: true, data, error: null }), { status: 200 });
let userId = 1;
beforeEach(() => {
  clearSession();
  userId = 1;
  window.history.replaceState(null, '', '/#/');
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (url) => {
    const p = String(url).split('?')[0];
    if (p.endsWith('/meta/genres')) return envelope({ genres: [{ id: 1, name: '문학' }] });
    if (p.endsWith('/meta/emotions')) return envelope({ emotions: [{ id: 1, name: '위로' }] });
    if (p.endsWith('/auth/reissue') || p.endsWith('/auth/login'))
      return envelope({ accessToken: 'token' + userId });
    if (p.endsWith('/users/me'))
      return envelope({
        id: userId,
        nickname: '사용자' + userId,
        email: userId + '@example.test',
        bio: null,
        monthlyGoal: 3,
        genres: [],
        emotions: [],
      });
    if (p.endsWith('/notifications')) return envelope({ notifications: [], hasNext: false });
    if (p.endsWith('/notifications/unread-count')) return envelope({ unreadCount: 0 });
    if (p.endsWith('/notification-settings')) return envelope({ likeEnabled: true });
    if (p.endsWith('/auth/logout')) return envelope(null);
    throw Error('Unexpected ' + p);
  });
});
afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  clearSession();
});

it('clears private editor, flags, shelves, cached book flags and dialogs across account changes', async () => {
  const { result } = renderHook(() => useAppController());
  await waitFor(() => expect(result.current.a.backend?.ready).toBe(true));
  act(() => {
    const a = result.current.a;
    a.setEditor({ ...BLANK, id: 56, title: 'A의 비공개 임시저장', content: '개인 내용' });
    a.setDrafts([{ ...BLANK, id: 56, title: 'A의 초안 목록' }]);
    a.setDirty(true);
    a.setQuoteOpen(true);
    a.confirm('A의 확인창', '이전 계정', () => {});
    a.setRemoteFlag?.('liked', 88, true);
    a.setRemoteFlag?.('saved', 88, true);
    a.setRemoteFlag?.('followed', 19, true);
    a.setRemoteShelf?.(99, 'WISH');
    a.backend!.cacheBooks([{ id: 99, title: '이전 계정 책', isWished: true } as never]);
  });
  await act(async () => {
    await result.current.a.backend!.logout();
  });
  expect(result.current.a.auth).toBe(false);
  expect(result.current.a.profile.id).toBeUndefined();
  expect(result.current.a.profile.email).toBeUndefined();
  expect(result.current.a.editor).toEqual(BLANK);
  expect(result.current.a.drafts).toEqual([]);
  expect(result.current.a.liked).toEqual([]);
  expect(result.current.a.saved).toEqual([]);
  expect(result.current.a.followed).toEqual([]);
  expect(result.current.a.shelves).toEqual({});
  expect(result.current.a.catalog?.books).toEqual([]);
  expect(result.current.a.dirty).toBe(false);
  expect(result.current.a.quoteOpen).toBe(false);
  expect(result.current.question).toBeNull();
  userId = 2;
  await act(async () => {
    await result.current.a.backend!.login('b@example.test', 'unused');
  });
  expect(result.current.a.profile.id).toBe(2);
  render(
    <LanguageProvider>
      <AppContext.Provider value={result.current.a}>
        <Editor />
      </AppContext.Provider>
    </LanguageProvider>,
  );
  expect(screen.queryByDisplayValue('A의 비공개 임시저장')).toBeNull();
  expect(screen.queryByDisplayValue('개인 내용')).toBeNull();
});

it('clears private state on session expiry while keeping catalog metadata usable', async () => {
  const { result } = renderHook(() => useAppController());
  await waitFor(() => expect(result.current.a.backend?.ready).toBe(true));
  act(() => {
    result.current.a.setEditor({ ...BLANK, content: '비공개 내용' });
    result.current.a.setRemoteFlag?.('liked', 88, true);
  });
  act(() => {
    clearSession();
    window.dispatchEvent(new Event('shiori:session-expired'));
  });
  expect(result.current.a.auth).toBe(false);
  expect(result.current.a.editor).toEqual(BLANK);
  expect(result.current.a.liked).toEqual([]);
  expect(result.current.a.backend?.ready).toBe(true);
  expect(result.current.a.catalog?.genres[0].name).toBe('문학');
});
