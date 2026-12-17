import { clearReports, reportSlot, invalidateReviewReports } from '@/api/reportCache';
import { act, cleanup, fireEvent, render, renderHook, screen } from '@testing-library/react';
import { afterEach, beforeEach, expect, it, vi } from 'vitest';
import type { BookReportResponse, UserReportResponse } from '@/api/contracts';
import { booksApi, usersApi } from '@/api/services';
import { ApiError, clearSession, setSession } from '@/api/http';
import { useReportData } from '@/pages/api/useReportData';
vi.mock('@/components/shiori/ReportChart', () => ({
  ReportChart: ({ title }: { title: string }) => <div>{title}</div>,
}));
import { ApiBookReport, ApiUserReport, BookReportView } from '@/pages/api/ApiReports';

beforeEach(() => {
  vi.useFakeTimers();
  vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('visible');
});
afterEach(() => {
  cleanup();
  clearReports();
  vi.restoreAllMocks();
  vi.useRealTimers();
  localStorage.clear();
});

const book: BookReportResponse = {
  bookId: 520,
  bookTitle: '책',
  bookAuthor: '작가',
  pages: ['EMOTION_ANALYSIS'],
  aiSummary: null,
  readerAnalysis: {
    sampleSize: 3,
    ageGroups: [],
    genders: [],
    ageGenderGroups: [],
    primaryGroups: [],
  },
  emotionAnalysis: {
    reviewSample: 2,
    includesAiScore: true,
    emotions: [{ id: 1, name: '위로', score: 0.7 }],
    topEmotions: [],
  },
  readerReaction: null,
  insights: {} as BookReportResponse['insights'],
  generatedAt: '2026-10-15T01:00:00Z',
  expiresAt: '2026-10-16T01:00:00Z',
};

it('keeps reader analysis available with the real sample count while the server omits it below five readers', () => {
  render(<BookReportView report={book} />);
  expect(screen.getByRole('tab', { name: '독자 분석' })).toBeTruthy();
  expect(screen.getByRole('region', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('true');
  expect(screen.getByRole('tab', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('true');
  expect(
    screen.getByRole('tab', { name: 'AI 요약' }).querySelector('.report-ai-tab-spinner'),
  ).toBeTruthy();
  fireEvent.click(screen.getByRole('tab', { name: '독자 분석' }));
  expect(screen.getByText('데이터 수집 중')).toBeTruthy();
  expect(screen.getByText(/읽음 등록 독자 3명/)).toBeTruthy();
  expect(screen.getByText(/독자가 5명 이상이면/)).toBeTruthy();
  expect(screen.queryByText('독자의 연령대')).toBeNull();
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getByText('책을 읽고 남은 감정')).toBeTruthy();
});

it('populates the always-present AI summary and reader data without resetting the active report page, then stops polling', async () => {
  const ready: BookReportResponse = {
    ...book,
    pages: ['AI_SUMMARY', 'READER_ANALYSIS', 'EMOTION_ANALYSIS'],
    aiSummary: '첫 조회 이후 생성된 AI 요약',
    readerAnalysis: {
      sampleSize: 5,
      ageGroups: [{ label: '30대', count: 5, ratio: 1 }],
      genders: [{ label: 'FEMALE', count: 5, ratio: 1 }],
      ageGenderGroups: [],
      primaryGroups: [],
    },
    insights: { EMOTION_ANALYSIS: '새로 생성된 서버 해설' } as BookReportResponse['insights'],
  };
  const loader = vi.spyOn(booksApi, 'report').mockResolvedValueOnce(book).mockResolvedValue(ready);
  await act(async () => {
    render(<ApiBookReport id={520} />);
  });
  expect(screen.getByRole('tab', { name: 'AI 요약' }).hasAttribute('disabled')).toBe(false);
  expect(screen.getByRole('region', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('true');
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  await act(async () => {
    await vi.advanceTimersByTimeAsync(5_000);
  });
  expect(loader).toHaveBeenCalledTimes(2);
  expect(screen.getByRole('tab', { name: '감정 분석' }).getAttribute('aria-selected')).toBe('true');
  expect(screen.getAllByText('새로 생성된 서버 해설')).toHaveLength(1);
  fireEvent.click(screen.getByRole('tab', { name: '독자 분석' }));
  expect(screen.getByText('독자의 연령대')).toBeTruthy();
  expect(screen.queryByText('데이터 수집 중')).toBeNull();
  fireEvent.click(screen.getByRole('tab', { name: 'AI 요약' }));
  expect(screen.getByText(ready.aiSummary!)).toBeTruthy();
  expect(screen.getByRole('region', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('false');
  expect(
    screen.getByRole('tab', { name: 'AI 요약' }).querySelector('.report-ai-tab-spinner'),
  ).toBeNull();
  await act(async () => {
    await vi.advanceTimersByTimeAsync(60_000);
  });
  expect(loader).toHaveBeenCalledTimes(2);
});

it('retains the keyword subpage during an in-flight refresh and incorporates a newly generated user AI comment', async () => {
  const pending: UserReportResponse = {
    reviewSample: 12,
    pages: ['READING_PATTERN', 'EMOTION_VOLUME', 'FAVORITE_GENRES', 'RECENT_KEYWORDS'],
    readingPattern: { monthly: [{ month: '2026-10', count: 2 }] },
    emotionVolume: [{ id: 1, name: '위로', count: 4 }],
    favoriteGenres: [{ id: 1, name: '문학', count: 12, ratio: 1 }],
    recentKeywords: Array.from({ length: 10 }, (_, i) => ({ id: i, name: '태그' + i, count: 1 })),
    recentKeywordFrom: '2026-07-15',
    aiComment: null,
    generatedAt: book.generatedAt,
    expiresAt: book.expiresAt,
  };
  let complete!: (report: UserReportResponse) => void;
  const loader = vi
    .spyOn(usersApi, 'report')
    .mockResolvedValueOnce(pending)
    .mockImplementationOnce(
      () =>
        new Promise((resolve) => {
          complete = resolve;
        }),
    );
  await act(async () => {
    render(<ApiUserReport id={77} />);
  });
  fireEvent.click(screen.getByRole('tab', { name: '키워드' }));
  fireEvent.click(screen.getByRole('button', { name: '다음 키워드 페이지' }));
  expect(screen.getByText('키워드 페이지 2 / 2')).toBeTruthy();
  await act(async () => {
    await vi.advanceTimersByTimeAsync(5_000);
  });
  expect(screen.getByText('#태그9')).toBeTruthy();
  expect(screen.getByRole('button', { name: '리포트 새로고침' }).hasAttribute('disabled')).toBe(
    true,
  );
  await act(async () => {
    complete({
      ...pending,
      pages: ['AI_SUMMARY', ...pending.pages],
      aiComment: '나중에 생성된 개인 AI 해석',
    });
  });
  expect(screen.getByRole('tab', { name: '키워드' }).getAttribute('aria-selected')).toBe('true');
  expect(screen.getByText('키워드 페이지 2 / 2')).toBeTruthy();
  expect(screen.getByRole('button', { name: '리포트 새로고침' }).hasAttribute('disabled')).toBe(
    false,
  );
  fireEvent.click(screen.getByRole('tab', { name: 'AI 요약' }));
  expect(screen.getByText('나중에 생성된 개인 AI 해석')).toBeTruthy();
  expect(loader).toHaveBeenCalledTimes(2);
});

it('keeps existing data after a background error and refreshes when returning to the tab', async () => {
  const pending = (r: { summary: string | null }) => !r.summary;
  const loader = vi
    .fn()
    .mockResolvedValueOnce({ summary: null })
    .mockRejectedValueOnce(new Error('temporary failure'))
    .mockResolvedValue({ summary: 'ready' });
  const hook = renderHook(() => useReportData(1, loader, pending));
  await act(async () => {});
  await act(async () => {
    await vi.advanceTimersByTimeAsync(5_000);
  });
  expect(hook.result.current.data).toEqual({ summary: null });
  expect(hook.result.current.error).toBe('temporary failure');
  expect(hook.result.current.loading).toBe(false);
  await act(async () => {
    window.dispatchEvent(new Event('focus'));
  });
  expect(hook.result.current.data).toEqual({ summary: 'ready' });
  expect(hook.result.current.error).toBe('');
});

it('pauses background polling while hidden, resumes on visibility and stops after unmount', async () => {
  const visibility = vi.spyOn(document, 'visibilityState', 'get').mockReturnValue('visible');
  const loader = vi.fn().mockResolvedValue({ summary: null });
  const pending = (r: { summary: string | null }) => !r.summary;
  const hook = renderHook(() => useReportData(1, loader, pending));
  await act(async () => {});
  visibility.mockReturnValue('hidden');
  await act(async () => {
    document.dispatchEvent(new Event('visibilitychange'));
    await vi.advanceTimersByTimeAsync(30_000);
  });
  expect(loader).toHaveBeenCalledTimes(1);
  visibility.mockReturnValue('visible');
  await act(async () => {
    document.dispatchEvent(new Event('visibilitychange'));
  });
  expect(loader).toHaveBeenCalledTimes(2);
  hook.unmount();
  await act(async () => {
    await vi.advanceTimersByTimeAsync(30_000);
    window.dispatchEvent(new Event('focus'));
  });
  expect(loader).toHaveBeenCalledTimes(2);
});

it('aborts an older report request on navigation and ignores its late response', async () => {
  let oldSignal: AbortSignal | undefined;
  let finish!: (value: { summary: string }) => void;
  const loader = vi.fn((id: number, signal: AbortSignal) => {
    if (id === 1) {
      oldSignal = signal;
      return new Promise<{ summary: string }>((resolve) => {
        finish = resolve;
      });
    }
    return Promise.resolve({ summary: 'second report' });
  });
  const pending = () => false;
  const hook = renderHook(({ id }) => useReportData(id, loader, pending), {
    initialProps: { id: 1 },
  });
  hook.rerender({ id: 2 });
  await act(async () => {});
  expect(oldSignal?.aborted).toBe(true);
  expect(hook.result.current.data?.summary).toBe('second report');
  await act(async () => {
    finish({ summary: 'stale first report' });
  });
  expect(hook.result.current.data?.summary).toBe('second report');
});

it('does not poll a 204 user result or retry authentication failures automatically', async () => {
  const loader = vi.fn().mockResolvedValueOnce(undefined);
  const pending = () => true;
  const hook = renderHook(() => useReportData(1, loader, pending));
  await act(async () => {});
  await act(async () => {
    await vi.advanceTimersByTimeAsync(60_000);
  });
  expect(loader).toHaveBeenCalledTimes(1);
  expect(hook.result.current.loading).toBe(false);
  hook.unmount();
  const auth = vi
    .fn()
    .mockResolvedValueOnce({})
    .mockRejectedValue(new ApiError(401, 'UNAUTHORIZED', 'login'));
  renderHook(() => useReportData(2, auth, pending));
  await act(async () => {});
  await act(async () => {
    await vi.advanceTimersByTimeAsync(5_000);
  });
  await act(async () => {
    await vi.advanceTimersByTimeAsync(60_000);
  });
  expect(auth).toHaveBeenCalledTimes(2);
});

it('shows the AI card and enabled tab during the initial book request instead of a report-wide loading screen', async () => {
  let complete!: (value: BookReportResponse) => void;
  vi.spyOn(booksApi, 'report').mockImplementation(
    () =>
      new Promise((resolve) => {
        complete = resolve;
      }),
  );
  render(<ApiBookReport id={520} />);
  expect(screen.getByRole('tab', { name: 'AI 요약' }).hasAttribute('disabled')).toBe(false);
  const summary = screen.getByRole('region', { name: 'AI 요약' });
  expect(summary.getAttribute('aria-busy')).toBe('true');
  expect(summary.textContent).toContain('AI 요약을 불러오고 있어요.');
  expect(document.querySelector('.route-loading')).toBeNull();
  await act(async () => {
    complete(book);
  });
  expect(screen.getByRole('region', { name: 'AI 요약' }).textContent).toContain(
    'AI 요약을 준비 중이에요.',
  );
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getByText('책을 읽고 남은 감정')).toBeTruthy();
  expect(screen.getByRole('tab', { name: 'AI 요약' }).hasAttribute('disabled')).toBe(false);
});

it('keeps the user AI card during initial loading, retryable error and a 204 collecting result', async () => {
  let fail!: (error: Error) => void;
  vi.spyOn(usersApi, 'report')
    .mockImplementationOnce(
      () =>
        new Promise((_, reject) => {
          fail = reject;
        }),
    )
    .mockResolvedValue(undefined);
  render(<ApiUserReport id={77} />);
  expect(screen.getByRole('region', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('true');
  expect(screen.getByRole('tab', { name: 'AI 요약' }).hasAttribute('disabled')).toBe(false);
  await act(async () => {
    fail(new Error('temporary failure'));
  });
  expect(screen.getByRole('alert').textContent).toContain('AI 요약을 불러오지 못했어요.');
  expect(screen.getByRole('region', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('false');
  await act(async () => {
    fireEvent.click(screen.getByRole('button', { name: '다시 불러오기' }));
  });
  expect(screen.getByRole('tab', { name: 'AI 요약' }).hasAttribute('disabled')).toBe(false);
  expect(screen.getByRole('region', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('false');
  expect(screen.getByText('공개 리뷰가 5개 이상 쌓이면 독서 리포트가 열려요.')).toBeTruthy();
});

it.each(['book', 'user'] as const)(
  'renders cached %s data immediately while revalidating',
  async (kind) => {
    const pending = () => false;
    let finish!: (value: string) => void;
    const loader = vi
      .fn()
      .mockResolvedValueOnce('first')
      .mockImplementationOnce(
        () =>
          new Promise<string>((resolve) => {
            finish = resolve;
          }),
      );
    const open = () => renderHook(() => useReportData(51, loader, pending, kind));
    const first = open();
    await act(async () => {});
    first.unmount();
    const next = open();
    expect(next.result.current.data).toBe('first');
    expect(next.result.current.loading).toBe(false);
    expect(next.result.current.refreshing).toBe(true);
    await act(async () => {
      finish('second');
    });
    expect(next.result.current.data).toBe('second');
    await act(async () => {
      await vi.advanceTimersByTimeAsync(30000);
    });
    expect(loader).toHaveBeenCalledTimes(2);
  },
);

it('bounds the cache, expires entries and isolates sessions including late writes', () => {
  for (let id = 0; id <= 50; id++) reportSlot('book', id).store(id);
  expect(reportSlot('book', 0).read()).toBeUndefined();
  expect(reportSlot('book', 1).read()).toBe(1);
  vi.advanceTimersByTime(300000);
  expect(reportSlot('book', 50).read()).toBeUndefined();
  const previous = reportSlot('user', 1);
  previous.store('private');
  setSession('other', false);
  previous.store('late');
  expect(reportSlot('user', 1).read()).toBeUndefined();
  reportSlot('user', 1).store('other');
  clearSession();
  expect(reportSlot('user', 1).read()).toBeUndefined();
});

it('invalidates affected reports and covers edits with an unknown prior book', () => {
  for (const kind of ['book', 'user'] as const)
    for (const id of [1, 2]) reportSlot(kind, id).store(kind);
  invalidateReviewReports(1, 2);
  expect(reportSlot('user', 1).read()).toBeUndefined();
  expect(reportSlot('book', 2).read()).toBeUndefined();
  expect(reportSlot('user', 2).read()).toBe('user');
  expect(reportSlot('book', 1).read()).toBe('book');
  invalidateReviewReports(1, undefined);
  expect(reportSlot('book', 1).read()).toBeUndefined();
});

it('retains cached data on temporary failure but clears it on permission denial', async () => {
  reportSlot('user', 1).store('private');
  const loader = vi
    .fn()
    .mockRejectedValueOnce(new Error('offline'))
    .mockRejectedValueOnce(new ApiError(403, 'FORBIDDEN', 'denied'));
  const hook = renderHook(() => useReportData(1, loader, Boolean, 'user'));
  await act(async () => {});
  expect(hook.result.current.data).toBe('private');
  await act(async () => {
    hook.result.current.retry();
  });
  expect(hook.result.current.data).toBeUndefined();
  expect(reportSlot('user', 1).read()).toBeUndefined();
});
