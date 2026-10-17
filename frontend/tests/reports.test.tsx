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
it('shows book cards and lists with API counts, ratios and scores without requiring server pages', async () => {
  const user = userEvent.setup();
  const report: BookReportResponse = {
    bookId: 1,
    bookTitle: 'Book',
    bookAuthor: 'Author',
    pages: ['READER_ANALYSIS', 'EMOTION_ANALYSIS'],
    aiSummary: null,
    readerAnalysis: {
      sampleSize: 5,
      ageGroups: [{ label: '20대', count: 4, ratio: 1 }],
      genders: [{ label: 'FEMALE', count: 3, ratio: 0.75 }],
      ageGenderGroups: [],
      primaryGroups: [],
    },
    emotionAnalysis: {
      reviewSample: 4,
      includesAiScore: true,
      emotions: [{ id: 9, name: '위로', score: 0.25 }],
      topEmotions: [],
    },
    readerReaction: null,
    insights: {} as BookReportResponse['insights'],
    generatedAt: '',
    expiresAt: '',
  };
  const view = render(<BookReportView report={report} />);
  await user.click(screen.getByRole('tab', { name: '독자 분석' }));
  expect(screen.getByRole('region', { name: '독자의 연령대' }).textContent).toContain(
    '20대4명100%',
  );
  expect(screen.getByRole('region', { name: '독자의 성별' }).textContent).toContain('여성3명75%');
  expect(screen.queryByText('0.250')).toBeNull();
  expect(screen.getByRole('button', { name: '이전 독서 리포트' }).hasAttribute('disabled')).toBe(
    false,
  );
  await user.click(screen.getByRole('button', { name: '다음 독서 리포트' }));
  expect(screen.getByRole('region', { name: '책을 읽고 남은 감정' }).textContent).toContain(
    '위로25%',
  );
  expect(screen.queryByRole('region', { name: '독자의 연령대' })).toBeNull();
  view.rerender(<BookReportView report={{ ...report, pages: ['EMOTION_ANALYSIS'] }} />);
  expect(screen.queryByText('독자의 성별')).toBeNull();
  expect(screen.getByRole('region', { name: '책을 읽고 남은 감정' }).textContent).toContain(
    '위로25%',
  );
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
  expect(screen.getByRole('region', { name: '독자의 반응' })).toBeTruthy();
  expect(screen.queryByRole('region', { name: '책을 읽고 남은 감정' })).toBeNull();
  expect(screen.getByRole('button', { name: '다음 독서 리포트' }).hasAttribute('disabled')).toBe(
    true,
  );
  await user.click(screen.getByRole('button', { name: '이전 독서 리포트' }));
  expect(screen.getByRole('region', { name: '책을 읽고 남은 감정' })).toBeTruthy();
  expect(screen.queryByRole('region', { name: '독자의 반응' })).toBeNull();
  expect(screen.queryByText('독자의 연령대')).toBeNull();
});
it('uses the personal API counts and ratios on separate pages and shows the empty-report state', async () => {
  const report: UserReportResponse = {
    reviewSample: 7,
    pages: ['AI_SUMMARY', 'READING_PATTERN', 'FAVORITE_GENRES'],
    readingPattern: { monthly: [{ month: '2026-10', count: 7 }] },
    emotionVolume: [],
    favoriteGenres: [{ id: 101, name: '문학', count: 6, ratio: 0.857 }],
    recentKeywords: [],
    recentKeywordFrom: '',
    aiComment: '실제 API 해석',
    generatedAt: '',
    expiresAt: '',
  };
  const view = render(<UserReportView report={report} />);
  expect(screen.getByText('실제 API 해석')).toBeTruthy();
  expect(screen.queryByText('2026-10: 7')).toBeNull();
  const user = userEvent.setup();
  await user.click(screen.getByRole('tab', { name: '독서 흐름' }));
  expect(screen.getByText('2026-10: 7').closest('section')?.getAttribute('data-kind')).toBe('bar');
  expect(screen.queryByText('실제 API 해석')).toBeNull();
  await user.click(screen.getByRole('tab', { name: '장르' }));
  expect(screen.getByRole('region', { name: '나의 장르 지도' }).textContent).toContain('문학');
  expect(screen.getByRole('region', { name: '나의 장르 지도' }).textContent).toContain('6개');
  expect(screen.getByRole('tabpanel').textContent).toContain('85.7%');
  view.rerender(<UserReportView report={{ ...report, pages: ['DATA_COLLECTING'] }} />);
  await user.click(screen.getByRole('tab', { name: 'AI 요약' }));
  expect(screen.getByText('공개 리뷰가 5개 이상 쌓이면 독서 리포트가 열려요.')).toBeTruthy();
  expect(screen.getByRole('tab', { name: 'AI 요약' }).hasAttribute('disabled')).toBe(false);
});

it('renders reader cross counts, API insights and AI reaction counts without rewriting the payload', async () => {
  const report: BookReportResponse = {
    bookId: 702,
    bookTitle: '서버 도서',
    bookAuthor: '서버 작가',
    pages: ['READER_ANALYSIS', 'READER_REACTION'],
    aiSummary: null,
    readerAnalysis: {
      sampleSize: 7,
      ageGroups: [{ label: '40대', count: 7, ratio: 1 }],
      genders: [
        { label: 'FEMALE', count: 5, ratio: 0.714 },
        { label: 'MALE', count: 2, ratio: 0.286 },
      ],
      ageGenderGroups: [
        { ageGroup: '40대', gender: 'FEMALE', count: 5, ratio: 0.714 },
        { ageGroup: '40대', gender: 'MALE', count: 2, ratio: 0.286 },
      ],
      primaryGroups: [{ ageGroup: '40대', gender: 'FEMALE', count: 5, ratio: 0.714 }],
    },
    emotionAnalysis: null,
    readerReaction: {
      averageRating: 7.13,
      ratingCount: 8,
      reviewCount: 9,
      aiReviewCount: 2,
      likeCount: 17,
      wishCount: 4,
      ratingDistribution: [{ score: 7, count: 8 }],
      topHashtags: [],
    },
    insights: {
      READER_ANALYSIS: '서버가 보낸 독자 해설',
      READER_REACTION: '서버가 보낸 반응 해설',
    } as BookReportResponse['insights'],
    generatedAt: '2026-10-15T01:00:00Z',
    expiresAt: '2026-10-16T01:00:00Z',
  };
  const before = JSON.stringify(report);
  render(<BookReportView report={report} />);
  const user = userEvent.setup();
  await user.click(screen.getByRole('tab', { name: '독자 분석' }));
  expect(screen.getByRole('region', { name: '연령 × 성별 인원' }).textContent).toContain('5명');
  expect(
    screen.getByRole('region', { name: '연령 × 성별 인원' }).querySelector('.report-featured-card')
      ?.textContent,
  ).toContain('5명');
  expect(screen.getByText('서버가 보낸 독자 해설')).toBeTruthy();
  await user.click(screen.getByRole('tab', { name: '독자 반응' }));
  expect(screen.getByRole('region', { name: '독자의 반응' }).textContent).toContain(
    'AI 작성 리뷰2개',
  );
  expect(screen.getByRole('tabpanel').textContent).not.toContain('AI 작성 리뷰 2개 포함');
  expect(screen.getByRole('tabpanel').textContent).toContain('7.13');
  expect(screen.getByText('서버가 보낸 반응 해설')).toBeTruthy();
  expect(JSON.stringify(report)).toBe(before);
});
