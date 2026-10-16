import { act, cleanup, fireEvent, render, screen, within } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import type { BookReportResponse } from '@/api/contracts';
import { usersApi } from '@/api/services';
import { LanguageProvider, useLanguage } from '@/i18n/LanguageProvider';
import { ApiUserReport, BookReportView } from '@/pages/api/ApiReports';

// Canvas drawing is checked with the real Chart.js instance in browser QA.
vi.mock('chart.js', async (importOriginal) => {
  const actual = await importOriginal<typeof import('chart.js')>();
  return {
    ...actual,
    Chart: class {
      static defaults = { font: {} };
      static register() {}
      destroy() {}
    },
  };
});

afterEach(() => {
  cleanup();
  vi.restoreAllMocks();
  localStorage.clear();
});

const empty: BookReportResponse = {
  bookId: 1,
  bookTitle: '자료 없는 책',
  bookAuthor: '작가',
  pages: ['DATA_COLLECTING'],
  aiSummary: null,
  readerAnalysis: {
    sampleSize: 0,
    ageGroups: [],
    genders: [],
    ageGenderGroups: [],
    primaryGroups: [],
  },
  emotionAnalysis: { reviewSample: 0, includesAiScore: false, emotions: [], topEmotions: [] },
  readerReaction: {
    averageRating: null,
    ratingCount: 0,
    reviewCount: 0,
    aiReviewCount: 0,
    likeCount: 0,
    wishCount: 0,
    ratingDistribution: [],
    topHashtags: [],
  },
  insights: {} as BookReportResponse['insights'],
  generatedAt: '',
  expiresAt: '',
};

function JapaneseButton() {
  const { setLanguage } = useLanguage();
  return <button onClick={() => setLanguage('ja')}>JP</button>;
}

it('switches reaction details using only the top buttons and preserves selection through refresh and language changes', () => {
  const report: BookReportResponse = {
    ...empty,
    readerReaction: {
      ...empty.readerReaction!,
      averageRating: 8,
      ratingCount: 1,
      reviewCount: 1,
      ratingDistribution: [{ score: 8, count: 1 }],
      topHashtags: [{ id: 4, name: '인생책', count: 2 }],
    },
  };
  const view = render(
    <LanguageProvider>
      <JapaneseButton />
      <BookReportView report={report} />
    </LanguageProvider>,
  );
  vi.spyOn(HTMLCanvasElement.prototype, 'getContext').mockReturnValue(null);
  fireEvent.click(screen.getByRole('tab', { name: '독자 반응' }));
  expect(screen.getByRole('region', { name: '독자의 반응' })).toBeTruthy();
  expect(screen.queryByText('#인생책')).toBeNull();
  expect(screen.queryByRole('navigation', { name: '독자 반응 페이지' })).toBeNull();
  fireEvent.click(screen.getByRole('button', { name: '평점 분포' }));
  expect(screen.getByRole('img', { name: '평점 분포' })).toBeTruthy();
  expect(within(screen.getByRole('table', { name: '평점 분포' })).getAllByRole('row')).toHaveLength(
    10,
  );
  expect(
    within(screen.getByRole('table', { name: '평점 분포' })).getAllByRole('row')[7].textContent,
  ).toBe('81개');
  expect(screen.queryByRole('region', { name: '독자의 반응' })).toBeNull();
  fireEvent.click(screen.getByRole('button', { name: '해시태그' }));
  expect(screen.getByText('#인생책')).toBeTruthy();
  expect(screen.getByRole('button', { name: '해시태그' }).getAttribute('aria-pressed')).toBe(
    'true',
  );
  view.rerender(
    <LanguageProvider>
      <JapaneseButton />
      <BookReportView report={{ ...report, aiSummary: '새로 도착한 요약' }} />
    </LanguageProvider>,
  );
  expect(screen.getByRole('button', { name: '해시태그' }).getAttribute('aria-pressed')).toBe(
    'true',
  );
  fireEvent.click(screen.getByRole('button', { name: 'JP' }));
  expect(screen.getByRole('button', { name: 'ハッシュタグ' }).getAttribute('aria-pressed')).toBe(
    'true',
  );
  expect(screen.getByText('#인생책')).toBeTruthy();
});

it('retains all four book sections and shows collection guidance instead of empty tables or fabricated charts', () => {
  render(<BookReportView report={empty} />);
  expect(screen.getAllByRole('tab').map((x) => x.textContent)).toEqual([
    'AI 요약',
    '독자 분석',
    '감정 분석',
    '독자 반응',
  ]);
  for (const name of ['AI 요약', '독자 분석', '감정 분석', '독자 반응']) {
    fireEvent.click(screen.getByRole('tab', { name }));
    expect(within(screen.getByRole('tabpanel')).getByText('데이터 수집 중')).toBeTruthy();
    expect(screen.queryByRole('table')).toBeNull();
    expect(document.querySelector('canvas, .report-ai-tab-spinner')).toBeNull();
  }
});

it('keeps AI-only emotion scores including zero and separately identifies AI-only reaction reviews', () => {
  const report: BookReportResponse = {
    ...empty,
    pages: ['EMOTION_ANALYSIS', 'READER_REACTION'],
    emotionAnalysis: {
      reviewSample: 0,
      includesAiScore: true,
      emotions: [
        { id: 1, name: '위로', score: 0.8 },
        { id: 2, name: '긴장', score: 0 },
      ],
      topEmotions: [],
    },
    readerReaction: {
      ...empty.readerReaction!,
      reviewCount: 1,
      aiReviewCount: 1,
      ratingCount: 1,
      averageRating: 8,
      ratingDistribution: [{ score: 8, count: 1 }],
    },
  };
  const before = JSON.stringify(report);
  render(<BookReportView report={report} />);
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getByText('AI 예상 감정 점수')).toBeTruthy();
  expect(screen.getByRole('region', { name: '책을 읽고 남은 감정' }).textContent).toContain(
    '위로80%',
  );
  expect(screen.getByRole('region', { name: '책을 읽고 남은 감정' }).textContent).toContain(
    '긴장0%',
  );
  expect(screen.queryByText('데이터 수집 중')).toBeNull();
  fireEvent.click(screen.getByRole('tab', { name: '독자 반응' }));
  expect(screen.getByRole('region', { name: '독자의 반응' }).textContent).toContain('8.00');
  expect(screen.getByText('현재 리뷰와 평점에는 AI 초기 리뷰만 포함돼요.')).toBeTruthy();
  expect(document.querySelector('canvas')).toBeNull();
  expect(JSON.stringify(report)).toBe(before);
});

it('shows independent merged emotion percentages without renormalizing or recalculating API scores', () => {
  const report: BookReportResponse = {
    ...empty,
    emotionAnalysis: {
      reviewSample: 1,
      includesAiScore: true,
      emotions: [
        { id: 1, name: '슬픔', score: 0.917 },
        { id: 2, name: '감동', score: 0.833 },
      ],
      topEmotions: [],
    },
  };
  const original = JSON.stringify(report);
  render(<BookReportView report={report} />);
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  const emotions = screen.getByRole('region', { name: '책을 읽고 남은 감정' });
  expect(emotions.textContent).toContain('슬픔91.7%');
  expect(emotions.textContent).toContain('감동83.3%');
  expect(screen.getByText('AI·독자 반응 종합 점수')).toBeTruthy();
  expect(screen.getByText('AI와 독자 리뷰 반영')).toBeTruthy();
  expect(JSON.stringify(report)).toBe(original);
  expect(document.querySelector('canvas')).toBeNull();
});

it('uses one reaction explanation, preferring a nonblank server insight and retaining fallback text', () => {
  const report: BookReportResponse = {
    ...empty,
    readerReaction: { ...empty.readerReaction!, reviewCount: 2, ratingCount: 2, aiReviewCount: 1 },
    insights: {
      ...empty.insights,
      READER_REACTION:
        '등록 평점 2개의 평균은 8.5점이에요. 리뷰 집계에는 AI 작성분 1건이 포함돼요.',
    },
  };
  const view = render(<BookReportView report={report} />);
  fireEvent.click(screen.getByRole('tab', { name: '독자 반응' }));
  const section = screen.getByRole('region', { name: '독자 반응 상세' });
  expect(section.querySelectorAll('.report-server-insight, .report-sample-note')).toHaveLength(1);
  expect(section.querySelector('.report-server-insight')?.textContent).toBe(
    report.insights.READER_REACTION,
  );
  view.rerender(
    <BookReportView
      report={{ ...report, insights: { ...report.insights, READER_REACTION: ' ' } }}
    />,
  );
  expect(section.querySelectorAll('.report-server-insight, .report-sample-note')).toHaveLength(1);
  expect(section.querySelector('.report-sample-note')?.textContent).toContain('AI 작성 리뷰');
});

it('does not treat an all-zero score array as missing and keeps the actual reader sample guard', () => {
  render(
    <BookReportView
      report={{
        ...empty,
        readerAnalysis: {
          ...empty.readerAnalysis!,
          sampleSize: 4,
          ageGroups: [{ label: '20대', count: 4, ratio: 1 }],
        },
        emotionAnalysis: {
          reviewSample: 0,
          includesAiScore: true,
          emotions: [{ id: 1, name: '위로', score: 0 }],
          topEmotions: [],
        },
      }}
    />,
  );
  fireEvent.click(screen.getByRole('tab', { name: '독자 분석' }));
  expect(screen.getByText('데이터 수집 중')).toBeTruthy();
  expect(screen.queryByRole('table')).toBeNull();
  expect(screen.getByText(/읽음 등록 독자 4명/)).toBeTruthy();
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getByRole('region', { name: '책을 읽고 남은 감정' }).textContent).toContain('0%');
  expect(screen.queryByText('데이터 수집 중')).toBeNull();
});

it('shows wish-only reactions while marking missing ratings and keywords on separate pages', () => {
  render(
    <BookReportView
      report={{ ...empty, readerReaction: { ...empty.readerReaction!, wishCount: 1 } }}
    />,
  );
  fireEvent.click(screen.getByRole('tab', { name: '독자 반응' }));
  const stats = within(screen.getByRole('region', { name: '독자의 반응' }));
  expect(stats.getByText('찜').closest('.report-featured-card')?.textContent).toContain('1개');
  expect(stats.getByText('평균 별점').closest('.report-featured-card')?.textContent).toContain('—');
  expect(screen.queryByText('데이터 수집 중')).toBeNull();
  fireEvent.click(screen.getByRole('button', { name: '평점 분포' }));
  expect(screen.getByText('데이터 수집 중')).toBeTruthy();
  fireEvent.click(screen.getByRole('button', { name: '해시태그' }));
  expect(screen.getByText('데이터 수집 중')).toBeTruthy();
  expect(screen.queryByRole('region', { name: '평점 분포' })).toBeNull();
});

it('keeps all five user sections for a 204 response with collection guidance and no loading spinner', async () => {
  vi.spyOn(usersApi, 'report').mockResolvedValue(undefined);
  await act(async () => {
    render(<ApiUserReport id={77} />);
  });
  expect(screen.getAllByRole('tab')).toHaveLength(5);
  for (const name of ['AI 요약', '독서 흐름', '감정', '장르', '키워드']) {
    fireEvent.click(screen.getByRole('tab', { name }));
    expect(screen.getByText('데이터 수집 중')).toBeTruthy();
    expect(document.querySelector('canvas, .report-ai-tab-spinner')).toBeNull();
  }
});

it.each([0, 0.8])(
  'marks initialized emotion rows without AI or human samples as collecting (score %s)',
  (score) => {
    render(
      <BookReportView
        report={{
          ...empty,
          emotionAnalysis: {
            reviewSample: 0,
            includesAiScore: false,
            emotions: [{ id: 1, name: '공감', score }],
            topEmotions: [],
          },
        }}
      />,
    );
    expect(screen.getByText('데이터 수집 중')).toBeTruthy();
    expect(document.querySelector('.report-ai-tab-spinner')).toBeNull();
    fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
    expect(screen.getByText('데이터 수집 중')).toBeTruthy();
    expect(screen.queryByRole('region', { name: '책을 읽고 남은 감정' })).toBeNull();
    expect(document.querySelector('.report-source-badge')).toBeNull();
    expect(screen.queryByText('0%')).toBeNull();
  },
);

it('shows real reader-only zero percentages as a selection ratio in Korean and Japanese', () => {
  render(
    <LanguageProvider>
      <JapaneseButton />
      <BookReportView
        report={{
          ...empty,
          emotionAnalysis: {
            reviewSample: 3,
            includesAiScore: false,
            emotions: [{ id: 1, name: '공감', score: 0 }],
            topEmotions: [],
          },
        }}
      />
    </LanguageProvider>,
  );
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getByText('독자 감정 선택 비율')).toBeTruthy();
  expect(screen.getByText('0%')).toBeTruthy();
  expect(screen.queryByText('데이터 수집 중')).toBeNull();
  expect(screen.queryByText(/독자 인원 비율이 아니며/)).toBeNull();
  fireEvent.click(screen.getByRole('button', { name: 'JP' }));
  expect(screen.getByText('読者の感情選択率')).toBeTruthy();
  expect(screen.getByText('0%')).toBeTruthy();
});

it('keeps collecting when the AI flag exists but no emotion scores have arrived', () => {
  render(
    <BookReportView
      report={{
        ...empty,
        emotionAnalysis: {
          reviewSample: 0,
          includesAiScore: true,
          emotions: [],
          topEmotions: [],
        },
      }}
    />,
  );
  fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
  expect(screen.getByText('데이터 수집 중')).toBeTruthy();
  expect(screen.queryByText('AI 예상 감정 점수')).toBeNull();
});

it.each([
  { ai: true, sample: 0, label: 'AI만 반영', score: 0.8 },
  { ai: true, sample: 3, label: 'AI와 독자 리뷰 반영', score: 0.7 },
  { ai: false, sample: 3, label: '독자 리뷰만 반영', score: 0.6 },
])(
  'shows source $label and one API explanation without a duplicate frontend fallback',
  ({ ai, sample, label, score }) => {
    const report: BookReportResponse = {
      ...empty,
      pages: ['DATA_COLLECTING'],
      emotionAnalysis: {
        reviewSample: sample,
        includesAiScore: ai,
        emotions: [{ id: 1, name: '공감', score }],
        topEmotions: [],
      },
      insights: { ...empty.insights, EMOTION_ANALYSIS: '서버에서 전달한 감정 설명입니다.' },
    };
    const view = render(<BookReportView report={report} />);
    fireEvent.click(screen.getByRole('tab', { name: '감정 분석' }));
    expect(screen.getByText(label)).toBeTruthy();
    expect(screen.getByText(`${score * 100}%`)).toBeTruthy();
    expect(screen.getAllByText('서버에서 전달한 감정 설명입니다.')).toHaveLength(1);
    expect(document.querySelectorAll('.report-emotion-explanation')).toHaveLength(1);
    expect(
      screen.queryByText('실제 독자 리뷰가 없어 도서 정보에 기반한 AI 예상 감정 점수만 표시해요.'),
    ).toBeNull();
    expect(screen.queryByText('데이터 수집 중')).toBeNull();
    view.rerender(
      <BookReportView
        report={{ ...report, insights: { ...report.insights, EMOTION_ANALYSIS: ' ' } }}
      />,
    );
    expect(document.querySelectorAll('.report-emotion-explanation')).toHaveLength(1);
    expect(document.querySelector('.report-emotion-explanation')?.textContent.trim()).not.toBe('');
    expect(screen.queryByText('서버에서 전달한 감정 설명입니다.')).toBeNull();
  },
);
