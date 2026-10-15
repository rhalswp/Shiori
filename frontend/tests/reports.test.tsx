import { cleanup, render, screen } from '@testing-library/react';
import { afterEach, expect, it, vi } from 'vitest';
import userEvent from '@testing-library/user-event';
import type { BookReportResponse, UserReportResponse } from '@/api/contracts';
vi.mock('@/components/shiori/ReportChart', () => ({
  ReportChart: ({
    title,
    kind = 'bar',
    data,
  }: {
    title: string;
    kind?: string;
    data: { name: string; value: number }[];
  }) => (
    <section data-kind={kind}>
      <h3>{title}</h3>
      {data.map((point) => (
        <p key={point.name}>
          {point.name}: {point.value}
        </p>
      ))}
    </section>
  ),
}));
import { BookReportView, UserReportView } from '@/pages/api/ApiReports';
afterEach(cleanup);
it('moves charts with book report pages and respects enabled server data', async () => {
  const user = userEvent.setup();
  const report: BookReportResponse = {
    bookId: 1,
    bookTitle: 'Book',
    bookAuthor: 'Author',
    pages: ['READER_ANALYSIS', 'EMOTION_ANALYSIS'],
    aiSummary: null,
    readerAnalysis: {
      sampleSize: 4,
      ageGroups: [{ label: '20대', count: 4, ratio: 100 }],
      genders: [{ label: '여성', count: 3, ratio: 75 }],
      ageGenderGroups: [],
      primaryGroups: [],
    },
    emotionAnalysis: {
      reviewSample: 4,
      includesAiScore: true,
      emotions: [{ id: 9, name: '위로', score: 2.5 }],
      topEmotions: [],
    },
    readerReaction: null,
    insights: {} as BookReportResponse['insights'],
    generatedAt: '',
    expiresAt: '',
  };
  const view = render(<BookReportView report={report} />);
  expect(screen.getByText('20대: 4')).toBeTruthy();
  expect(screen.getByText('여성: 3').closest('section')?.getAttribute('data-kind')).toBe(
    'doughnut',
  );
  expect(screen.queryByText('위로: 2.5')).toBeNull();
  expect(screen.getByRole('button', { name: '이전 독서 리포트' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '다음 독서 리포트' }));
  expect(screen.getByText('위로: 2.5')).toBeTruthy();
  expect(screen.queryByText('20대: 4')).toBeNull();
  view.rerender(<BookReportView report={{ ...report, pages: ['EMOTION_ANALYSIS'] }} />);
  expect(screen.queryByText('독자의 성별')).toBeNull();
  expect(screen.getByText('위로: 2.5')).toBeTruthy();
  view.rerender(
    <BookReportView
      report={{
        ...report,
        pages: ['EMOTION_ANALYSIS', 'READER_REACTION'],
        readerReaction: {
          averageRating: 8,
          ratingCount: 1,
          reviewCount: 1,
          aiReviewCount: 0,
          likeCount: 1,
          wishCount: 0,
          ratingDistribution: [{ score: 8, count: 1 }],
          topHashtags: [],
        },
      }}
    />,
  );
  await user.click(screen.getByRole('button', { name: '다음 독서 리포트' }));
  expect(screen.getByRole('heading', { name: '독자의 반응' })).toBeTruthy();
  expect(screen.queryByRole('heading', { name: '책을 읽고 남은 감정' })).toBeNull();
  expect(screen.getByRole('button', { name: '다음 독서 리포트' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '이전 독서 리포트' }));
  expect(screen.getByRole('heading', { name: '책을 읽고 남은 감정' })).toBeTruthy();
  expect(screen.queryByRole('heading', { name: '독자의 반응' })).toBeNull();
  expect(screen.queryByText('독자의 연령대')).toBeNull();
});
it('uses the personal API counts rather than sample statistics and shows the empty-report state', () => {
  const report: UserReportResponse = {
    reviewSample: 7,
    pages: ['AI_SUMMARY', 'READING_PATTERN', 'FAVORITE_GENRES'],
    readingPattern: { monthly: [{ month: '2026-10', count: 7 }] },
    emotionVolume: [],
    favoriteGenres: [{ id: 101, name: '문학', count: 6, ratio: 85.7 }],
    recentKeywords: [],
    recentKeywordFrom: '',
    aiComment: '실제 API 해석',
    generatedAt: '',
    expiresAt: '',
  };
  const view = render(<UserReportView report={report} />);
  expect(screen.getByText('2026-10: 7').closest('section')?.getAttribute('data-kind')).toBe('line');
  expect(screen.getByText('문학: 6')).toBeTruthy();
  expect(screen.getByText('실제 API 해석')).toBeTruthy();
  view.rerender(<UserReportView report={{ ...report, pages: ['DATA_COLLECTING'] }} />);
  expect(screen.getByText('조금 더 기록하면 취향이 보여요')).toBeTruthy();
});
