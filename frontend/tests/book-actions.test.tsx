import { act, cleanup, render, renderHook, screen, waitFor } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
vi.mock('@/api/http', async (original) => ({
  ...(await original<typeof import('@/api/http')>()),
  API_MODE: true,
}));
import { clearSession } from '@/api/http';
import { bookView } from '@/api/adapters';
import { useAppController } from '@/state/useAppController';
import { AppContext, BLANK } from '@/state/AppContext';
import { Editor } from '@/pages/ReviewEditorPage';
import { LanguageProvider } from '@/i18n/LanguageProvider';
const book = {
  id: 339,
  title: '선택된 책',
  author: '도서 작가',
  thumbnailUrl: '/assets/reading-stack.png',
};
const detail = {
  id: 56,
  title: '불러온 리뷰',
  content: '저장된 본문',
  status: 'DRAFT',
  book,
  rating: 8,
  author: { id: 1, nickname: '독자', profileImageUrl: null },
  images: [{ id: 5, imageUrl: '/assets/reading-coffee.png', displayOrder: 0, isThumbnail: true }],
  emotions: [{ id: 1, name: '위로' }],
  hashtags: [{ id: 1, name: '책' }],
  likeCount: 0,
  commentCount: 0,
  bookmarkCount: 0,
  isLiked: false,
  isBookmarked: false,
  isMine: true,
};
const envelope = (data: unknown) =>
  new Response(JSON.stringify({ success: true, data, error: null }), { status: 200 });
const failure = () =>
  new Response(
    JSON.stringify({
      success: false,
      data: null,
      error: { code: 'SERVER_ERROR', message: '저장 실패' },
    }),
    { status: 500 },
  );
const detailGets = () =>
  vi.mocked(fetch).mock.calls.filter(([url]) => /\/books\/\d+$/.test(String(url)));
beforeEach(() => {
  clearSession();
  window.history.replaceState(null, '', '/#/');
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (url) => {
    const p = String(url).split('?')[0];
    if (p.endsWith('/meta/genres')) return envelope({ genres: [{ id: 1, name: '문학' }] });
    if (p.endsWith('/meta/emotions')) return envelope({ emotions: [{ id: 1, name: '위로' }] });
    if (p.endsWith('/auth/reissue')) return envelope({ accessToken: 'test-access' });
    if (p.endsWith('/users/me'))
      return envelope({ id: 1, nickname: '독자', monthlyGoal: 3, genres: [], emotions: [] });
    if (p.endsWith('/notifications')) return envelope({ notifications: [], hasNext: false });
    if (p.endsWith('/notifications/unread-count')) return envelope({ unreadCount: 0 });
    if (p.endsWith('/notification-settings')) return envelope({});
    if (p.endsWith('/reviews/56')) return envelope(detail);
    if (p.endsWith('/books')) return envelope({ content: [], totalPages: 0 });
    throw Error('Unexpected request: ' + p);
  });
});
afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  clearSession();
});
async function start() {
  const hook = renderHook(() => useAppController());
  await waitFor(() => expect(hook.result.current.a.backend?.ready).toBe(true));
  return hook;
}

it.each(['DRAFT', 'PUBLISHED'] as const)(
  'does not let a late %s save alter or navigate away from a newly started review',
  async (status) => {
    const original = vi.mocked(fetch).getMockImplementation()!;
    let finish!: (response: Response) => void;
    vi.mocked(fetch).mockImplementation(async (url, init) =>
      String(url).endsWith('/reviews') && init?.method === 'POST'
        ? new Promise((resolve) => {
            finish = resolve;
          })
        : original(url, init),
    );
    const { result } = await start();
    act(() => {
      result.current.a.openEditor();
      result.current.a.setEditor({
        ...BLANK,
        title: '이전 임시저장 요청',
        content: '이전 본문',
        bookId: 339,
        rating: 8,
        emotions: ['위로'],
      });
      result.current.a.setDirty(true);
    });
    let pending!: Promise<number>;
    act(() => {
      pending =
        status === 'DRAFT'
          ? result.current.a.backend!.saveDraft(result.current.a.editor)
          : result.current.a.backend!.publish(result.current.a.editor);
    });
    await waitFor(() => expect(finish).toBeDefined());
    act(() => {
      result.current.a.completeEditor?.('/books');
      result.current.a.openEditor();
      result.current.a.setEditor({ ...BLANK, title: '새로운 글', content: '새로운 내용' });
      result.current.a.setDirty(true);
    });
    await act(async () => {
      finish(envelope({ id: 99, status: 'DRAFT' }));
      await pending;
    });
    expect(result.current.a.editor).toMatchObject({
      id: 0,
      title: '새로운 글',
      content: '새로운 내용',
    });
    expect(result.current.a.dirty).toBe(true);
    expect(result.current.a.route).toBe('/write');
  },
);

it.each(['draft', 'edit'])(
  'ignores late %s loading after the user opens another screen',
  async (kind) => {
    const original = vi.mocked(fetch).getMockImplementation()!;
    let finish!: (response: Response) => void;
    vi.mocked(fetch).mockImplementation(async (url, init) =>
      String(url).endsWith('/reviews/56')
        ? new Promise((resolve) => {
            finish = resolve;
          })
        : original(url, init),
    );
    const { result } = await start();
    let pending: Promise<void> | undefined;
    act(() => {
      if (kind === 'draft') pending = result.current.a.backend!.loadDraft(56);
      else result.current.a.openEditor({ id: 56 } as never);
    });
    await waitFor(() => expect(finish).toBeDefined());
    act(() => result.current.a.nav('/books'));
    await act(async () => {
      finish(envelope({ ...detail, status: kind === 'draft' ? 'DRAFT' : 'PUBLISHED' }));
      await pending;
    });
    expect(result.current.a.route).toBe('/books');
    expect(result.current.a.editor).toEqual(BLANK);
  },
);

it.each(['DRAFT', 'PUBLISHED'] as const)(
  'still applies a successful %s save to the active editor',
  async (status) => {
    const original = vi.mocked(fetch).getMockImplementation()!;
    vi.mocked(fetch).mockImplementation(async (url, init) =>
      String(url).endsWith('/reviews') && init?.method === 'POST'
        ? envelope({ id: 99, status })
        : original(url, init),
    );
    const { result } = await start();
    act(() => {
      result.current.a.openEditor();
      result.current.a.setEditor({
        ...BLANK,
        title: '저장할 리뷰',
        content: '본문',
        bookId: 339,
        rating: 8,
        emotions: ['위로'],
      });
      result.current.a.setDirty(true);
    });
    await act(async () => {
      if (status === 'DRAFT') await result.current.a.backend!.saveDraft(result.current.a.editor);
      else await result.current.a.backend!.publish(result.current.a.editor);
    });
    expect(result.current.a.dirty).toBe(false);
    if (status === 'DRAFT') expect(result.current.a.editor.id).toBe(99);
    else expect(result.current.a.route).toBe('/reviews/99');
  },
);

it.each(['draft', 'published'])(
  'loads %s book, cover and review fields without book-detail GETs',
  async (mode) => {
    const original = vi.mocked(fetch).getMockImplementation()!;
    vi.mocked(fetch).mockImplementation(async (url, init) =>
      String(url).endsWith('/reviews/56')
        ? envelope({ ...detail, status: mode === 'draft' ? 'DRAFT' : 'PUBLISHED' })
        : original(url, init),
    );
    const { result } = await start();
    await act(async () => {
      if (mode === 'draft') await result.current.a.backend!.loadDraft(56);
      else result.current.a.openEditor({ id: 56 } as never);
    });
    await waitFor(() => expect(result.current.a.editor.title).toBe(detail.title));
    expect(result.current.a.editor).toMatchObject({
      content: detail.content,
      bookId: book.id,
      rating: 8,
      emotions: ['위로'],
      tags: ['책'],
      imageIds: [5],
    });
    expect(result.current.a.catalog?.books[0]).toMatchObject(book);
    if (mode === 'published') expect(result.current.a.route).toBe('/write');
    render(
      <LanguageProvider>
        <AppContext.Provider value={result.current.a}>
          <Editor />
        </AppContext.Provider>
      </LanguageProvider>,
    );
    expect(screen.getByText(book.title)).toBeTruthy();
    expect(screen.getByRole('img', { name: book.title + ' 표지' }).getAttribute('src')).toBe(
      book.thumbnailUrl,
    );
    expect(detailGets()).toEqual([]);
  },
);

it('allows an incomplete draft with no book and performs no detail fetch', async () => {
  const original = vi.mocked(fetch).getMockImplementation()!;
  vi.mocked(fetch).mockImplementation(async (url, init) =>
    String(url).endsWith('/reviews/56') ? envelope({ ...detail, book: null }) : original(url, init),
  );
  const { result } = await start();
  await act(async () => {
    await result.current.a.backend!.loadDraft(56);
  });
  expect(result.current.a.editor.bookId).toBe(0);
  expect(result.current.a.editor.content).toBe(detail.content);
  expect(detailGets()).toEqual([]);
});

it('preserves a cached cover, statistics and shelf flags when loading a partial book summary', async () => {
  const original = vi.mocked(fetch).getMockImplementation()!;
  vi.mocked(fetch).mockImplementation(async (url, init) =>
    String(url).endsWith('/reviews/56')
      ? envelope({ ...detail, book: { ...book, thumbnailUrl: null } })
      : original(url, init),
  );
  const { result } = await start();
  act(() =>
    result.current.a.backend!.cacheBooks([
      {
        ...bookView(book),
        metricsKnown: true,
        rating: 9,
        reviews: 12,
        views: 25,
        isRead: true,
        isWished: false,
      },
    ]),
  );
  await act(async () => {
    await result.current.a.backend!.loadDraft(56);
  });
  expect(result.current.a.catalog?.books[0]).toMatchObject({
    thumbnailUrl: book.thumbnailUrl,
    rating: 9,
    reviews: 12,
    views: 25,
    isRead: true,
    isWished: false,
  });
  expect(detailGets()).toEqual([]);
});

it('registers and removes wishes from 204 success responses without parsing JSON or fetching detail', async () => {
  const original = vi.mocked(fetch).getMockImplementation()!;
  const json = vi.fn();
  vi.mocked(fetch).mockImplementation(async (url, init) => {
    if (String(url).endsWith('/books/339/wish')) {
      const response = new Response(null, { status: 204 });
      response.json = json;
      return response;
    }
    return original(url, init);
  });
  const { result } = await start();
  act(() =>
    result.current.a.backend!.cacheBooks([{ ...bookView(book), isRead: false, isWished: false }]),
  );
  act(() => result.current.a.setShelf(339, 'WISH'));
  await waitFor(() => expect(result.current.a.shelves[339]).toBe('WISH'));
  expect(result.current.a.catalog?.books[0].isWished).toBe(true);
  act(() => result.current.a.backend!.cacheBooks([bookView({ ...book, reviewCount: 10 })]));
  expect(result.current.a.catalog?.books[0].isWished).toBe(true);
  act(() => result.current.a.setShelf(339, 'WISH'));
  await waitFor(() => expect(result.current.a.shelves[339]).toBeUndefined());
  expect(result.current.a.catalog?.books[0].isWished).toBe(false);
  expect(
    vi
      .mocked(fetch)
      .mock.calls.filter(([url]) => String(url).endsWith('/wish'))
      .map(([, init]) => init?.method),
  ).toEqual(['POST', 'DELETE']);
  expect(json).not.toHaveBeenCalled();
  expect(detailGets()).toEqual([]);
});

it.each([true, false])(
  'uses both server flags for a read response with isWished=%s',
  async (isWished) => {
    const original = vi.mocked(fetch).getMockImplementation()!;
    vi.mocked(fetch).mockImplementation(async (url, init) =>
      String(url).endsWith('/books/339/read')
        ? envelope({ isRead: true, isWished, readAt: '2026-10-16' })
        : original(url, init),
    );
    const { result } = await start();
    act(() =>
      result.current.a.backend!.cacheBooks([{ ...bookView(book), isRead: false, isWished: true }]),
    );
    act(() => result.current.a.setShelf(339, 'READ'));
    await waitFor(() => expect(result.current.a.shelves[339]).toBe('READ'));
    expect(result.current.a.catalog?.books[0]).toMatchObject({ isRead: true, isWished });
    expect(detailGets()).toEqual([]);
  },
);

it.each(['WISH', 'READ'] as const)(
  'keeps shelf and cached state unchanged when %s fails',
  async (kind) => {
    const original = vi.mocked(fetch).getMockImplementation()!;
    vi.mocked(fetch).mockImplementation(async (url, init) =>
      /\/books\/339\/(wish|read)$/.test(String(url)) ? failure() : original(url, init),
    );
    const { result } = await start();
    act(() =>
      result.current.a.backend!.cacheBooks([{ ...bookView(book), isRead: false, isWished: false }]),
    );
    act(() => result.current.a.setShelf(339, kind));
    await waitFor(() => expect(result.current.toast).toBe('저장 실패'));
    expect(result.current.a.shelves[339]).toBeUndefined();
    expect(result.current.a.catalog?.books[0]).toMatchObject({ isRead: false, isWished: false });
    expect(detailGets()).toEqual([]);
  },
);

it('waits for wish success, prevents duplicate clicks and keeps read books protected', async () => {
  const original = vi.mocked(fetch).getMockImplementation()!;
  let finish!: (response: Response) => void;
  vi.mocked(fetch).mockImplementation(async (url, init) =>
    String(url).endsWith('/books/339/wish')
      ? new Promise((resolve) => {
          finish = resolve;
        })
      : original(url, init),
  );
  const { result } = await start();
  act(() => {
    result.current.a.setShelf(339, 'WISH');
    result.current.a.setShelf(339, 'WISH');
  });
  expect(result.current.a.shelves[339]).toBeUndefined();
  expect(vi.mocked(fetch).mock.calls.filter(([url]) => String(url).endsWith('/wish'))).toHaveLength(
    1,
  );
  await act(async () => {
    finish(new Response(null, { status: 204 }));
  });
  await waitFor(() => expect(result.current.a.shelves[339]).toBe('WISH'));
  act(() => result.current.a.setRemoteShelf?.(339, 'READ'));
  act(() => result.current.a.setShelf(339, 'WISH'));
  expect(vi.mocked(fetch).mock.calls.filter(([url]) => String(url).endsWith('/wish'))).toHaveLength(
    1,
  );
  expect(result.current.a.shelves[339]).toBe('READ');
  expect(detailGets()).toEqual([]);
});
