import { cleanup, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, expect, it, vi } from 'vitest';
import type { BookReportResponse, UserReportResponse } from '@/api/contracts';
import { LanguageProvider, useLanguage } from '@/i18n/LanguageProvider';
vi.mock('@/components/shiori/ReportChart', () => ({
  ReportChart: ({ title }: { title: string }) => <div>{title}</div>,
}));
import { BookReportView, UserReportView } from '@/pages/api/ApiReports';
import { DemoBookReport } from '@/components/shiori/ReadingReport';
afterEach(() => {
  cleanup();
  localStorage.clear();
});

it('lets the local demo advance through summary, readers, emotions and reactions', async () => {
  const user = userEvent.setup();
  render(<DemoBookReport />);
  expect(screen.getByRole('region', { name: 'AI 요약' })).toBeTruthy();
  expect(screen.getByRole('button', { name: '이전 독서 리포트' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '다음 독서 리포트' }));
  expect(screen.queryByRole('region', { name: 'AI 요약' })).toBeNull();
  expect(screen.getByText('독자의 연령대')).toBeTruthy();
  expect(screen.getByText('독자의 성별')).toBeTruthy();
  await user.click(screen.getByRole('button', { name: '다음 독서 리포트' }));
  expect(screen.queryByText('독자의 연령대')).toBeNull();
  expect(screen.getByText('책을 읽고 남은 감정')).toBeTruthy();
  await user.click(screen.getByRole('button', { name: '다음 독서 리포트' }));
  expect(screen.queryByText('책을 읽고 남은 감정')).toBeNull();
  expect(screen.getByText('독자의 반응')).toBeTruthy();
  expect(screen.getByRole('button', { name: '다음 독서 리포트' }).hasAttribute('disabled')).toBe(
    true,
  );
});

const personal: UserReportResponse = {
  reviewSample: 20,
  pages: ['AI_SUMMARY', 'READING_PATTERN', 'EMOTION_VOLUME', 'FAVORITE_GENRES', 'RECENT_KEYWORDS'],
  readingPattern: {
    monthly: [
      { month: '2026-09', count: 14 },
      { month: '2026-10', count: 17 },
    ],
  },
  emotionVolume: [{ id: 2, name: '공감', count: 9 }],
  favoriteGenres: [{ id: 9, name: '문학', count: 12, ratio: 0.6 }],
  recentKeywords: [{ id: 4, name: '성장', count: 3 }],
  recentKeywordFrom: '2026-07-13',
  aiComment: '사람의 마음을 따라가는 독서\n서버가 작성한 두 번째 문단',
  generatedAt: '2026-10-13T01:00:00Z',
  expiresAt: '2026-10-14T01:00:00Z',
};
function LocaleButton() {
  const { setLanguage } = useLanguage();
  return <button onClick={() => setLanguage('ja')}>JP</button>;
}

it('separates AI summary and statistical explanations, follows pages and keeps selection in Japanese', async () => {
  const user = userEvent.setup();
  render(
    <LanguageProvider>
      <LocaleButton />
      <UserReportView report={personal} />
    </LanguageProvider>,
  );
  expect(
    within(screen.getByRole('region', { name: 'AI 요약' })).getByText(/사람의 마음/),
  ).toBeTruthy();
  expect(screen.getByRole('tabpanel').textContent).toContain('서버가 작성한 두 번째 문단');
  expect(screen.getByText(/공개 리뷰 20개/)).toBeTruthy();
  expect(screen.getAllByRole('tab').map((tab) => tab.textContent)).toEqual([
    'AI 요약',
    '독서 흐름',
    '감정',
    '장르',
    '키워드',
  ]);
  await user.click(screen.getByRole('tab', { name: '독서 흐름' }));
  expect(screen.getByRole('tabpanel').textContent).toContain('31권');
  expect(screen.queryByRole('region', { name: 'AI 요약' })).toBeNull();
  await user.click(screen.getByRole('tab', { name: '키워드' }));
  expect(screen.getByRole('tabpanel').textContent).toContain('#성장');
  expect(screen.getByRole('tabpanel').textContent).toContain('2026-07-13');
  await user.keyboard('{Home}');
  expect(screen.getByRole('tab', { name: 'AI 요약' }).getAttribute('aria-selected')).toBe('true');
  await user.click(screen.getByRole('tab', { name: '감정' }));
  await user.click(screen.getByRole('button', { name: 'JP' }));
  expect(screen.getByRole('tab', { name: '感情' }).getAttribute('aria-selected')).toBe('true');
  expect(screen.getByRole('tabpanel').textContent).toContain('共感');
  expect(screen.queryByText(/서버가 작성한 두 번째 문단/)).toBeNull();
});

it('keeps all book sections in a stable order and moves tables with their explanations', async () => {
  const user = userEvent.setup();
  const report: BookReportResponse = {
    bookId: 1,
    bookTitle: '책',
    bookAuthor: '작가',
    pages: ['READER_REACTION', 'EMOTION_ANALYSIS'],
    aiSummary: null,
    readerAnalysis: null,
    emotionAnalysis: {
      reviewSample: 8,
      includesAiScore: true,
      emotions: [{ id: 3, name: '감동', score: 0.8 }],
      topEmotions: [{ id: 3, name: '감동', score: 0.8 }],
    },
    readerReaction: {
      averageRating: 8.25,
      ratingCount: 4,
      reviewCount: 8,
      aiReviewCount: 1,
      likeCount: 3,
      wishCount: 6,
      ratingDistribution: [{ score: 8, count: 4 }],
      topHashtags: [{ id: 2, name: '관계', count: 2 }],
    },
    insights: {
      READER_REACTION: '서버 반응 설명',
      EMOTION_ANALYSIS: '서버 감정 설명',
      READER_ANALYSIS: '비활성 독자 설명',
    } as BookReportResponse['insights'],
    generatedAt: personal.generatedAt,
    expiresAt: personal.expiresAt,
  };
  const view = render(<BookReportView report={report} />);
  expect(screen.getByRole('region', { name: 'AI 요약' }).getAttribute('aria-busy')).toBe('true');
  expect(screen.getAllByRole('tab').map((tab) => tab.textContent)).toEqual([
    'AI 요약',
    '독자 분석',
    '감정 분석',
    '독자 반응',
  ]);
  await user.click(screen.getByRole('tab', { name: '독자 반응' }));
  expect(screen.getByRole('tabpanel').textContent).toContain('8.25');
  expect(screen.queryByText('#관계')).toBeNull();
  await user.click(screen.getByRole('button', { name: '해시태그' }));
  expect(screen.getByRole('tabpanel').textContent).toContain('#관계');
  expect(screen.queryByText('비활성 독자 설명')).toBeNull();
  expect(screen.getByRole('region', { name: '독자 반응 상세' })).toBeTruthy();
  await user.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getAllByText('서버 감정 설명')).toHaveLength(1);
  expect(screen.getByText('책을 읽고 남은 감정')).toBeTruthy();
  expect(screen.queryByText('독자의 반응')).toBeNull();
  expect(screen.getByText(/생성/).querySelector('time')?.getAttribute('dateTime')).toBe(
    personal.generatedAt,
  );
  view.rerender(
    <BookReportView
      report={{
        ...report,
        pages: ['DATA_COLLECTING'],
        aiSummary: null,
        readerAnalysis: null,
        emotionAnalysis: null,
        readerReaction: null,
      }}
    />,
  );
  await user.click(screen.getByRole('tab', { name: 'AI 요약' }));
  expect(screen.getByText('데이터 수집 중')).toBeTruthy();
  expect(screen.getByText('AI 요약을 만들기 위한 독서 기록을 모으고 있어요.')).toBeTruthy();
  expect(screen.queryByText('비활성 요약')).toBeNull();
});

it('shows the book summary as its own page, handles pending summaries and a single available page', async () => {
  const report: BookReportResponse = {
    bookId: 2,
    bookTitle: '책',
    bookAuthor: '작가',
    pages: ['AI_SUMMARY', 'EMOTION_ANALYSIS', 'EMOTION_ANALYSIS'],
    aiSummary: '서버 요약',
    readerAnalysis: null,
    readerReaction: null,
    emotionAnalysis: {
      reviewSample: 5,
      includesAiScore: false,
      emotions: [{ id: 3, name: '감동', score: 0.6 }],
      topEmotions: [],
    },
    insights: {} as BookReportResponse['insights'],
    generatedAt: '',
    expiresAt: '',
  };
  const view = render(
    <LanguageProvider>
      <LocaleButton />
      <BookReportView report={report} />
    </LanguageProvider>,
  );
  expect(screen.getByRole('region', { name: 'AI 요약' }).textContent).toContain('서버 요약');
  expect(screen.getAllByRole('tab').map((tab) => tab.textContent)).toEqual([
    'AI 요약',
    '독자 분석',
    '감정 분석',
    '독자 반응',
  ]);
  expect(screen.queryByText('책을 읽고 남은 감정')).toBeNull();
  const user = userEvent.setup();
  await user.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getByText('책을 읽고 남은 감정')).toBeTruthy();
  expect(screen.queryByText('서버 요약')).toBeNull();
  await user.click(screen.getByRole('button', { name: 'JP' }));
  expect(screen.getByRole('tab', { name: '感情分析' }).getAttribute('aria-selected')).toBe('true');
  await user.click(screen.getByRole('tab', { name: 'AI要約' }));
  expect(screen.getByText('서버 요약')).toBeTruthy();
  view.rerender(
    <LanguageProvider>
      <BookReportView report={{ ...report, pages: ['AI_SUMMARY'], aiSummary: null }} />
    </LanguageProvider>,
  );
  expect(screen.getByRole('button', { name: '次の読書レポート' }).hasAttribute('disabled')).toBe(
    false,
  );
  expect(screen.getByRole('region', { name: 'AI要約' }).textContent).toContain('AI要約を準備中');
});
