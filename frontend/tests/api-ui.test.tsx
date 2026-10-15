import { act, cleanup, render, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
vi.mock('@/api/http', async (importOriginal) => ({
  ...(await importOriginal<typeof import('@/api/http')>()),
  API_MODE: true,
}));
import App from '@/app/App';
import { LanguageProvider } from '@/i18n/LanguageProvider';
import { clearSession } from '@/api/http';
const envelope = (data: unknown, status = 200) =>
  new Response(
    JSON.stringify({ success: true, data, error: null, timestamp: '2026-10-12T05:00:00Z' }),
    { status },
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
const book = {
  id: 401,
  isbn: '9780000000000',
  title: '실제 서버 도서',
  author: '서버 작가',
  publisher: null,
  thumbnailUrl: null,
  publishedAt: null,
  bookIntro: null,
  toc: null,
  authorIntro: null,
  genre: { id: 101, name: '문학' },
  averageRating: null,
  ratingCount: 0,
  reviewCount: 0,
  viewCount: 0,
  isWished: false,
  isRead: false,
  topEmotions: [],
  popularHashtags: [],
};
let authenticated = false;
beforeEach(() => {
  authenticated = false;
  clearSession();
  localStorage.clear();
  window.history.replaceState(null, '', '/#/books');
  vi.spyOn(globalThis, 'fetch').mockImplementation(async (url) => {
    const path = String(url).split('?')[0];
    if (path.endsWith('/meta/genres'))
      return envelope({ genres: [{ id: 101, name: '문학', displayOrder: 8 }] });
    if (path.endsWith('/meta/emotions'))
      return envelope({ emotions: [{ id: 702, name: '위로', emoji: null, displayOrder: 0 }] });
    if (path.endsWith('/auth/reissue'))
      return authenticated ? envelope({ accessToken: 'test-access' }) : unauthorized();
    if (path.endsWith('/users/me'))
      return envelope({
        id: 77,
        email: 'reader@example.com',
        nickname: '서버독자',
        profileImageUrl: null,
        bio: null,
        birthYear: 2000,
        gender: 'NONE',
        monthlyGoal: 3,
        genres: [{ id: 101, name: '문학' }],
        emotions: [{ id: 702, name: '위로' }],
      });
    if (path.endsWith('/notification-settings'))
      return envelope({
        likeEnabled: true,
        commentEnabled: true,
        replyEnabled: true,
        followEnabled: true,
        newReviewEnabled: true,
      });
    if (path.endsWith('/notifications/unread-count')) return envelope({ unreadCount: 0 });
    if (path.endsWith('/notifications'))
      return envelope({ notifications: [], page: 0, size: 20, hasNext: false });
    if (path.endsWith('/books/401/report'))
      return envelope({
        bookId: 401,
        bookTitle: book.title,
        bookAuthor: book.author,
        pages: ['DATA_COLLECTING'],
        aiSummary: null,
        readerAnalysis: null,
        emotionAnalysis: null,
        readerReaction: null,
        insights: {},
        generatedAt: '2026-10-12',
        expiresAt: '2026-10-13',
      });
    if (path.endsWith('/books/401/sentences')) return envelope({ sentences: [] });
    if (path.endsWith('/books/401')) return envelope(book);
    if (path.endsWith('/books'))
      return envelope({
        content: [book],
        page: 0,
        size: 12,
        totalElements: 1,
        totalPages: 1,
        first: true,
        last: true,
      });
    if (path.endsWith('/reviews'))
      return new Response(
        JSON.stringify({
          success: false,
          data: null,
          error: { code: 'REVIEW_ALREADY_EXISTS', message: '이미 발행한 리뷰가 있어요.' },
        }),
        { status: 409 },
      );
    throw new Error('Unexpected API in test: ' + path);
  });
});
afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  clearSession();
});
const start = () =>
  render(
    <LanguageProvider>
      <App />
    </LanguageProvider>,
  );

function reviewFixture(id: number) {
  return {
    id,
    title: `도서 리뷰 ${id}`,
    thumbnailUrl: null,
    summary: '리뷰 본문',
    rating: 8,
    book: { id: 401, title: book.title, author: book.author },
    author: { id: 77, nickname: '독자', profileImageUrl: null },
    emotions: [],
    hashtags: [],
    likeCount: 1,
    commentCount: 0,
    bookmarkCount: 0,
    isLiked: false,
    isBookmarked: false,
    publishedAt: null,
  };
}

it('shows four book reviews per cursor page, replaces cards and supports previous-page navigation', async () => {
  const fallback = vi.mocked(fetch).getMockImplementation()!;
  const requests: URL[] = [];
  vi.mocked(fetch).mockImplementation(async (url, options) => {
    const request = new URL(String(url), 'http://localhost');
    if (request.pathname.endsWith('/reviews') && request.searchParams.has('bookId')) {
      requests.push(request);
      const next = request.searchParams.get('cursor') === 'next-four';
      return envelope({
        content: (next ? [5, 6] : [1, 2, 3, 4]).map(reviewFixture),
        hasNext: !next,
        nextCursor: next ? null : 'next-four',
      });
    }
    return fallback(url, options);
  });
  window.history.replaceState(null, '', '/#/books/401');
  start();
  const user = userEvent.setup();
  await user.click(await screen.findByRole('tab', { name: '리뷰' }));
  await screen.findByRole('heading', { name: '도서 리뷰 4' });
  expect(document.querySelectorAll('.book-review-grid article')).toHaveLength(4);
  expect(screen.getByRole('button', { name: '이전 리뷰 페이지' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '다음 리뷰 페이지' }));
  await screen.findByRole('heading', { name: '도서 리뷰 5' });
  expect(screen.queryByRole('heading', { name: '도서 리뷰 1' })).toBeNull();
  expect(document.querySelectorAll('.book-review-grid article')).toHaveLength(2);
  expect(screen.getByRole('button', { name: '다음 리뷰 페이지' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '이전 리뷰 페이지' }));
  await screen.findByRole('heading', { name: '도서 리뷰 1' });
  expect(document.querySelectorAll('.book-review-grid article')).toHaveLength(4);
  expect(requests.map((r) => r.searchParams.get('cursor'))).toEqual([null, 'next-four', null]);
  expect(
    requests.every(
      (r) => r.searchParams.get('size') === '4' && r.searchParams.get('bookId') === '401',
    ),
  ).toBe(true);
  await user.click(screen.getByRole('button', { name: '日本語' }));
  expect(screen.getByRole('navigation', { name: 'レビューページ' }).textContent).toContain(
    'ページ 1',
  );
  await user.click(screen.getByRole('button', { name: '次のレビューページ' }));
  await screen.findByRole('heading', { name: '도서 리뷰 5' });
});

it('retries a failed book-review page at the same cursor without duplicating the first page', async () => {
  const fallback = vi.mocked(fetch).getMockImplementation()!;
  let fail = true;
  const requested: (string | null)[] = [];
  vi.mocked(fetch).mockImplementation(async (url, options) => {
    const request = new URL(String(url), 'http://localhost');
    if (request.pathname.endsWith('/reviews') && request.searchParams.has('bookId')) {
      const cursor = request.searchParams.get('cursor');
      requested.push(cursor);
      if (cursor && fail)
        return new Response(
          JSON.stringify({
            success: false,
            data: null,
            error: { code: 'SERVER_ERROR', message: '일시적인 오류' },
          }),
          { status: 500 },
        );
      return envelope({
        content: (cursor ? [5] : [1, 2, 3, 4]).map(reviewFixture),
        hasNext: !cursor,
        nextCursor: cursor ? null : 'next-four',
      });
    }
    return fallback(url, options);
  });
  window.history.replaceState(null, '', '/#/books/401');
  start();
  const user = userEvent.setup();
  await user.click(await screen.findByRole('tab', { name: '리뷰' }));
  await screen.findByRole('heading', { name: '도서 리뷰 4' });
  await user.click(screen.getByRole('button', { name: '다음 리뷰 페이지' }));
  await screen.findByText('데이터를 불러오지 못했어요');
  expect(screen.queryByRole('heading', { name: '도서 리뷰 1' })).toBeNull();
  fail = false;
  await user.click(screen.getByRole('button', { name: '다시 불러오기' }));
  await screen.findByRole('heading', { name: '도서 리뷰 5' });
  expect(document.querySelectorAll('.book-review-grid article')).toHaveLength(1);
  expect(requested).toEqual([null, 'next-four', 'next-four']);
});
it('keeps the develop goal-settings fix when the route contains a second hash', async () => {
  authenticated = true;
  window.history.replaceState(null, '', '/#/settings#goal');
  const scroll = vi.fn();
  Object.defineProperty(HTMLElement.prototype, 'scrollIntoView', {
    configurable: true,
    value: scroll,
  });
  start();
  await screen.findByRole('heading', { name: '이번 달, 나의 작은 약속' });
  expect(screen.queryByRole('heading', { name: '다시 만나 반가워요.' })).toBeNull();
  expect(window.location.hash).toBe('#/settings#goal');
  expect(scroll.mock.instances.some((element) => (element as HTMLElement).id === 'goal')).toBe(
    true,
  );
});

it('refreshes profile sentences after the develop sentence-change event', async () => {
  window.history.replaceState(null, '', '/#/users/77');
  const original = vi.mocked(fetch).getMockImplementation()!;
  let content = '문장 변경 전';
  vi.mocked(fetch).mockImplementation(async (url, init) => {
    const path = String(url).split('?')[0];
    if (path.endsWith('/users/77'))
      return envelope({
        id: 77,
        nickname: '서버독자',
        bio: null,
        profileImageUrl: null,
        followerCount: 0,
        followingCount: 0,
        reviewCount: 0,
        isMe: false,
        isFollowing: false,
      });
    if (path.endsWith('/users/77/reviews'))
      return envelope({ content: [], page: 0, size: 4, totalPages: 0, totalElements: 0 });
    if (path.endsWith('/users/77/sentences'))
      return envelope({ sentences: [{ id: 8, content, book: { id: 401, title: book.title } }] });
    return original(url, init);
  });
  start();
  await screen.findByText('문장 변경 전');
  content = '문장 변경 후';
  act(() => window.dispatchEvent(new Event('shiori:sentences-changed')));
  await screen.findByText('문장 변경 후');
  expect(screen.queryByText('문장 변경 전')).toBeNull();
});

describe('API-backed frontend', () => {
  it('renders curation book covers and carries each selected genre or emotion into review exploration', async () => {
    window.history.replaceState(null, '', '/#/');
    const original = vi.mocked(fetch).getMockImplementation()!;
    const item = (id: number) => ({
      id,
      title: '태그 리뷰 ' + id,
      thumbnailUrl: 'https://example.com/review-photo.jpg',
      rating: 8,
      likeCount: 3,
      book: { id: 402, title: '큐레이션 도서', author: '도서 작가' },
      author: { id: 88, nickname: '큐레이션 독자', profileImageUrl: null },
      publishedAt: '2026-10-12T00:00:00Z',
    });
    vi.mocked(fetch).mockImplementation(async (url, init) => {
      const u = new URL(String(url), 'http://localhost'),
        path = u.pathname;
      if (path.endsWith('/meta/genres'))
        return envelope({
          genres: [
            { id: 101, name: '문학', displayOrder: 0 },
            { id: 305, name: '철학', displayOrder: 1 },
          ],
        });
      if (path.endsWith('/meta/emotions'))
        return envelope({
          emotions: [
            { id: 702, name: '위로', displayOrder: 0 },
            { id: 901, name: '영감', displayOrder: 1 },
          ],
        });
      if (path.endsWith('/main/hero/common'))
        return envelope({ recentlyRead: book, genre: null, emotion: null });
      if (path.endsWith('/main/popular-reviews')) return envelope({ reviews: [] });
      if (path.endsWith('/main/best-books')) return envelope({ books: [] });
      if (path.endsWith('/main/recommended-books'))
        return envelope({ generatedDate: '2026-10-12', books: [] });
      if (path.endsWith('/main/sentences')) return envelope({ sentences: [] });
      if (path.endsWith('/main/curation'))
        return envelope({ reviews: [item(Number(u.searchParams.get('targetId')))] });
      if (path.endsWith('/books/402'))
        return envelope({
          ...book,
          id: 402,
          title: '큐레이션 도서',
          thumbnailUrl: 'https://example.com/full-book-cover.jpg',
        });
      if (path.endsWith('/reviews'))
        return envelope({ content: [], nextCursor: null, hasNext: false });
      return original(url, init);
    });
    const user = userEvent.setup();
    start();
    const genre = await screen.findByRole('region', { name: '장르 리뷰 큐레이션' });
    const emotion = screen.getByRole('region', { name: '감정 리뷰 큐레이션' });
    await within(genre).findByRole('img', { name: '큐레이션 도서 표지' });
    expect(
      (within(genre).getByRole('img', { name: '큐레이션 도서 표지' }) as HTMLImageElement).src,
    ).toBe('https://example.com/full-book-cover.jpg');
    await user.click(within(genre).getByRole('button', { name: '철학' }));
    await within(genre).findByRole('heading', { name: '태그 리뷰 305' });
    expect(within(genre).getByRole('button', { name: '철학' }).getAttribute('aria-pressed')).toBe(
      'true',
    );
    expect(within(emotion).getByRole('button', { name: '위로' }).getAttribute('aria-pressed')).toBe(
      'true',
    );
    await user.click(within(genre).getByRole('button', { name: '장르 리뷰 더보기' }));
    await waitFor(() =>
      expect(new URLSearchParams(window.location.hash.split('?')[1]).get('genre')).toBe('철학'),
    );
    await waitFor(() =>
      expect(
        vi
          .mocked(fetch)
          .mock.calls.some(
            ([url]) =>
              new URL(String(url), 'http://localhost').searchParams.get('genreIds') === '305',
          ),
      ).toBe(true),
    );
    await user.click(screen.getByRole('button', { name: 'Shiori 홈' }));
    const nextEmotion = await screen.findByRole('region', { name: '감정 리뷰 큐레이션' });
    await user.click(within(nextEmotion).getByRole('button', { name: '영감' }));
    await within(nextEmotion).findByRole('heading', { name: '태그 리뷰 901' });
    await user.click(screen.getByRole('button', { name: '日本語' }));
    expect(screen.getByRole('region', { name: '感情レビューキュレーション' })).toBeTruthy();
    await user.click(screen.getByRole('button', { name: '感情レビューをもっと見る' }));
    await waitFor(() =>
      expect(new URLSearchParams(window.location.hash.split('?')[1]).get('mood')).toBe('영감'),
    );
    await waitFor(() =>
      expect(
        vi
          .mocked(fetch)
          .mock.calls.some(
            ([url]) =>
              new URL(String(url), 'http://localhost').searchParams.get('emotionIds') === '901',
          ),
      ).toBe(true),
    );
    expect(await screen.findByRole('button', { name: 'インスピレーション' })).toHaveProperty(
      'ariaPressed',
      'true',
    );
  });

  it('deduplicates review cursors and starts a fresh cursor after filter changes', async () => {
    window.history.replaceState(null, '', '/#/reviews');
    const original = vi.mocked(fetch).getMockImplementation()!,
      cursor = 'opaque+/=cursor';
    const review = (id: number) => ({
      id,
      title: '서버 리뷰 ' + id,
      book: { id: 401, title: book.title, author: book.author, thumbnailUrl: null },
      author: { id: 88, nickname: '다른독자', profileImageUrl: null },
      thumbnailUrl: null,
      summary: '실제 요약',
      rating: 8,
      likeCount: 9,
      commentCount: 0,
      bookmarkCount: 0,
      isLiked: false,
      isBookmarked: false,
      emotions: [{ id: 702, name: '위로' }],
      hashtags: [{ id: 4, name: '서평' }],
      publishedAt: '2026-10-12T00:00:00Z',
    });
    vi.mocked(fetch).mockImplementation(async (url, init) => {
      const u = new URL(String(url), 'http://localhost');
      if (u.pathname === '/api/v1/reviews')
        return envelope({
          content: u.searchParams.has('cursor') ? [review(1), review(2)] : [review(1)],
          nextCursor: u.searchParams.has('cursor') ? null : cursor,
          hasNext: !u.searchParams.has('cursor'),
        });
      return original(url, init);
    });
    const user = userEvent.setup();
    start();
    await screen.findByRole('heading', { name: '서버 리뷰 1' }, { timeout: 8000 });
    await user.click(screen.getByRole('button', { name: '더 많은 리뷰 보기' }));
    await screen.findByRole('heading', { name: '서버 리뷰 2' });
    expect(screen.getAllByRole('heading', { name: '서버 리뷰 1' })).toHaveLength(1);
    expect(
      vi
        .mocked(fetch)
        .mock.calls.some(
          ([url]) => new URL(String(url), 'http://localhost').searchParams.get('cursor') === cursor,
        ),
    ).toBe(true);
    await user.click(screen.getByRole('tab', { name: '감정' }));
    await user.click(screen.getByRole('button', { name: '위로' }));
    await waitFor(() => {
      const calls = vi
        .mocked(fetch)
        .mock.calls.filter(
          ([url]) =>
            new URL(String(url), 'http://localhost').searchParams.get('emotionIds') === '702',
        );
      expect(calls.length).toBeGreaterThan(0);
      expect(new URL(String(calls.at(-1)![0]), 'http://localhost').searchParams.has('cursor')).toBe(
        false,
      );
    });
  });
  it('uses real metadata IDs for filters and keeps selection when language changes', async () => {
    const user = userEvent.setup();
    start();
    await screen.findByRole('heading', { name: book.title }, { timeout: 8000 });
    await user.click(screen.getByRole('button', { name: '문학' }));
    await waitFor(() =>
      expect(
        vi
          .mocked(fetch)
          .mock.calls.some(
            ([url]) =>
              new URL(String(url), 'http://localhost').searchParams.get('genreIds') === '101',
          ),
      ).toBe(true),
    );
    await user.click(screen.getByRole('button', { name: '日本語' }));
    expect(screen.getByRole('button', { name: '文学' }).getAttribute('aria-pressed')).toBe('true');
    expect(document.querySelector('.floating-write')).toBeNull();
    expect(screen.queryByText('달러구트 꿈 백화점')).toBeNull();
  });
  it('sends published book/metadata IDs and preserves text after a server rejection', async () => {
    authenticated = true;
    const user = userEvent.setup();
    start();
    await user.click(await screen.findByRole('button', { name: new RegExp(book.title) }));
    await user.click(await screen.findByRole('button', { name: '리뷰 쓰기' }));
    const title = await screen.findByRole('textbox', { name: '리뷰 제목' });
    const body = screen.getByRole('textbox', { name: '리뷰 본문' });
    await user.type(title, '나의 실제 리뷰');
    await user.type(body, '서버 오류가 나도 작성한 글을 보존합니다.');
    await user.click(screen.getByRole('button', { name: '8점' }));
    await user.click(screen.getByRole('button', { name: '위로' }));
    await user.click(screen.getByRole('button', { name: '리뷰 발행하기' }));
    expect(await screen.findByRole('alert')).toHaveProperty(
      'textContent',
      '이미 발행한 리뷰가 있어요.',
    );
    expect((title as HTMLInputElement).value).toBe('나의 실제 리뷰');
    expect(window.location.hash).toBe('#/write');
    const call = vi
      .mocked(fetch)
      .mock.calls.find(
        ([url, init]) => String(url) === '/api/v1/reviews' && init?.method === 'POST',
      );
    expect(JSON.parse(String(call?.[1]?.body))).toMatchObject({
      status: 'PUBLISHED',
      bookId: 401,
      rating: 8,
      emotionIds: [702],
      imageIds: [],
    });
    expect(JSON.parse(String(call?.[1]?.body))).not.toHaveProperty('isbn');
    const previous = vi.mocked(fetch).getMockImplementation()!;
    vi.mocked(fetch).mockImplementation(async (url, init) => {
      const path = String(url).split('?')[0];
      if (
        (path === '/api/v1/reviews' && init?.method === 'POST') ||
        (path === '/api/v1/reviews/321' && init?.method === 'PUT')
      )
        return envelope({ id: 321 });
      return previous(url, init);
    });
    await user.click(screen.getByRole('button', { name: '임시저장' }));
    await waitFor(() =>
      expect(
        vi
          .mocked(fetch)
          .mock.calls.some(
            ([url, init]) =>
              String(url) === '/api/v1/reviews' &&
              JSON.parse(String(init?.body ?? '{}')).status === 'DRAFT',
          ),
      ).toBe(true),
    );
    await waitFor(() =>
      expect(screen.getByRole('button', { name: '임시저장' }).hasAttribute('disabled')).toBe(false),
    );
    await user.type(title, ' 추가');
    await user.click(screen.getByRole('button', { name: '임시저장' }));
    await waitFor(() =>
      expect(
        vi
          .mocked(fetch)
          .mock.calls.some(
            ([url, init]) => String(url) === '/api/v1/reviews/321' && init?.method === 'PUT',
          ),
      ).toBe(true),
    );
    await user.click(screen.getByRole('button', { name: '日本語' }));
    expect((body as HTMLTextAreaElement).value).toBe('서버 오류가 나도 작성한 글을 보존합니다.');
  });
  it('shows four popular reviews in server order without number badges and keeps home section order', async () => {
    window.history.replaceState(null, '', '/#/');
    const original = vi.mocked(fetch).getMockImplementation()!;
    vi.mocked(fetch).mockImplementation(async (url, init) => {
      const path = String(url).split('?')[0];
      if (path.endsWith('/main/hero/common'))
        return envelope({ recentlyRead: book, genre: null, emotion: null });
      if (path.endsWith('/main/popular-reviews'))
        return envelope({
          reviews: Array.from({ length: 5 }, (_, i) => ({
            id: 991 + i,
            title: `서버 ${i + 1}위`,
            rating: 8,
            book,
            author: { id: 7 + i, nickname: '독자' },
            likeCount: i * 20,
          })),
        });
      if (path.endsWith('/main/best-books')) return envelope({ books: [] });
      if (path.endsWith('/main/recommended-books'))
        return envelope({ books: [], generatedDate: '2026-10-12' });
      if (path.endsWith('/main/sentences')) return envelope({ sentences: [] });
      if (path.endsWith('/main/curation')) return envelope({ reviews: [] });
      return original(url, init);
    });
    start();
    await screen.findByRole('heading', { name: '서버 1위' });
    const cards = [...document.querySelectorAll('.home-review-row .review-card')];
    expect(cards.map((card) => card.querySelector('h3')?.textContent)).toEqual([
      '서버 1위',
      '서버 2위',
      '서버 3위',
      '서버 4위',
    ]);
    expect(screen.queryByRole('heading', { name: '서버 5위' })).toBeNull();
    expect(document.querySelectorAll('.home-review-row .review-rank')).toHaveLength(0);
    const headings = [...document.querySelectorAll('.home-section h2')].map(
      (node) => node.textContent,
    );
    expect(headings[0]).toBe('다음 책장을 채울 이야기');
    expect(headings.at(-1)).toBe('독자가 고른 베스트 책');
  });
  it('loads anonymous bestseller filters exclusively, preserves server order and limits results to ten', async () => {
    window.history.replaceState(null, '', '/#/');
    const original = vi.mocked(fetch).getMockImplementation()!;
    const ranked = Array.from({ length: 11 }, (_, i) => ({
      id: 800 + i,
      title: '순위 도서 ' + (i + 1),
      author: '작가',
      thumbnailUrl: null,
      averageRating: i % 2 ? 9 : 0,
      ratingCount: i,
      reviewCount: 11 - i,
      wishCount: i,
    }));
    vi.mocked(fetch).mockImplementation(async (url, init) => {
      const u = new URL(String(url), 'https://shiori.test'),
        path = u.pathname;
      if (path.endsWith('/meta/genres'))
        return envelope({
          genres: [
            { id: 101, name: '문학', displayOrder: 1 },
            { id: 305, name: '철학', displayOrder: 2 },
          ],
        });
      if (path.endsWith('/main/hero/common'))
        return envelope({ recentlyRead: book, genre: null, emotion: null });
      if (path.endsWith('/main/popular-reviews')) return envelope({ reviews: [] });
      if (path.endsWith('/main/recommended-books'))
        return envelope({ books: [], generatedDate: '2026-10-12' });
      if (path.endsWith('/main/sentences')) return envelope({ sentences: [] });
      if (path.endsWith('/main/curation')) return envelope({ reviews: [] });
      if (path.endsWith('/main/best-books'))
        return envelope({
          books: u.searchParams.get('emotionId')
            ? [ranked[2], ranked[0]]
            : u.searchParams.get('genreId') === '305'
              ? []
              : ranked,
        });
      if (path.endsWith('/books')) return envelope({ content: [], totalPages: 0 });
      return original(url, init);
    });
    const user = userEvent.setup();
    start();
    const region = await screen.findByRole('region', { name: '베스트 책' });
    await within(region).findByRole('heading', { name: '순위 도서 10' });
    expect(within(region).queryByRole('heading', { name: '순위 도서 11' })).toBeNull();
    expect(within(region).getAllByText('0.00').length).toBeGreaterThan(0);
    await user.click(within(region).getByRole('button', { name: '위로' }));
    await within(region).findByRole('heading', { name: '순위 도서 3' });
    await waitFor(() =>
      expect(
        [...region.querySelectorAll('.best-book-title h4')].map((node) => node.textContent),
      ).toEqual(['순위 도서 3', '순위 도서 1']),
    );
    await user.click(screen.getByRole('button', { name: '日本語' }));
    expect(
      within(region).getByRole('button', { name: '癒やし' }).getAttribute('aria-pressed'),
    ).toBe('true');
    const requests = vi
      .mocked(fetch)
      .mock.calls.filter(([url]) => String(url).includes('/main/best-books'));
    for (const [url, init] of requests) {
      const params = new URL(String(url), 'https://shiori.test').searchParams;
      expect(Number(params.has('genreId')) + Number(params.has('emotionId'))).toBe(1);
      expect(new Headers(init?.headers).has('Authorization')).toBe(false);
    }
    expect(requests.some(([url]) => String(url).includes('emotionId=702'))).toBe(true);
    await user.click(screen.getByRole('button', { name: '한국어' }));
    await user.click(within(region).getByRole('button', { name: '철학' }));
    await within(region).findByText('이 조건의 베스트 책을 기다리고 있어요');
    expect(region.querySelectorAll('.best-book-card').length).toBe(0);
    await user.click(within(region).getByRole('button', { name: '더보기' }));
    await waitFor(() =>
      expect(new URLSearchParams(window.location.hash.split('?')[1]).get('genre')).toBe('철학'),
    );
  });
});
