import type { BookReportResponse, UserReportResponse } from '@/api/contracts';
import { booksApi, usersApi } from '@/api/services';
import { EmptyState } from '@/components/shiori';
import type { CSSProperties, ReactNode } from 'react';
import { ReportChart } from '@/components/shiori/ReportChart';
import { useLanguage } from '@/i18n/LanguageProvider';
import { ApiStatus } from './ApiStatus';
import { useRemoteData } from './useRemoteData';

export function BookReportView({ report }: { report: BookReportResponse }) {
  const { t } = useLanguage();
  const readers = report.pages.includes('READER_ANALYSIS') ? report.readerAnalysis : null;
  const emotions = report.pages.includes('EMOTION_ANALYSIS') ? report.emotionAnalysis : null;
  const reaction = report.pages.includes('READER_REACTION') ? report.readerReaction : null;
  if (!readers && !emotions && !reaction && !report.aiSummary)
    return (
      <EmptyState
        title={t('데이터 수집 중')}
        description={t('리뷰가 쌓이면 분석 결과를 볼 수 있어요.')}
      />
    );
  const charts: ReactNode[] = [];
  if (readers)
    charts.push(
      <ReportChart
        key="age"
        title="독자의 연령대"
        data={readers.ageGroups.map((point) => ({ name: point.label, value: point.count }))}
        valueLabel="독자 수"
      />,
      <ReportChart
        key="gender"
        title="독자의 성별"
        kind="doughnut"
        data={readers.genders.map((point) => ({ name: point.label, value: point.count }))}
        valueLabel="독자 수"
      />,
    );
  if (emotions)
    charts.push(
      <ReportChart
        key="emotion"
        title="책을 읽고 남은 감정"
        data={emotions.emotions.map((point) => ({ name: point.name, value: point.score }))}
      />,
    );
  if (reaction)
    charts.push(
      <ReportChart
        key="reaction"
        title="독자의 반응"
        data={reaction.ratingDistribution.map((point) => ({
          name: String(point.score),
          value: point.count,
        }))}
      />,
    );
  return (
    <>
      {charts.length > 0 && (
        <div
          className="report-grid chartjs-report-grid report-row"
          style={{ '--report-columns': charts.length } as CSSProperties}
        >
          {charts}
        </div>
      )}
      {report.pages.includes('AI_SUMMARY') && report.aiSummary && (
        <div className="report-summary">
          <h3>{t('AI 종합 해석')}</h3>
          <p>{report.aiSummary}</p>
        </div>
      )}
      {reaction && (
        <div className="report-reaction">
          <div className="book-detail-stats">
            <div>
              <b>{reaction.averageRating ?? '—'}</b>
              <small>{t('평균 별점')}</small>
            </div>
            <div>
              <b>{reaction.reviewCount}</b>
              <small>{t('리뷰')}</small>
            </div>
            <div>
              <b>{reaction.likeCount}</b>
              <small>{t('좋아요')}</small>
            </div>
          </div>
        </div>
      )}
      {Object.entries(report.insights ?? {})
        .filter(
          ([key, value]) =>
            value && report.pages.includes(key as BookReportResponse['pages'][number]),
        )
        .map(([key, value]) => (
          <p className="report-insight-note" key={key}>
            {value}
          </p>
        ))}
    </>
  );
}
export function UserReportView({ report }: { report: UserReportResponse }) {
  const { t } = useLanguage();
  if (!report.pages.length || report.pages.every((page) => page === 'DATA_COLLECTING'))
    return (
      <EmptyState
        title={t('조금 더 기록하면 취향이 보여요')}
        description={t('공개 리뷰가 5개 이상 쌓이면 독서 리포트가 열려요.')}
      />
    );
  return (
    <>
      <div
        className="report-grid chartjs-report-grid personal-chart-grid report-row"
        style={
          {
            '--report-columns':
              report.pages.filter((page) =>
                [
                  'READING_PATTERN',
                  'EMOTION_VOLUME',
                  'FAVORITE_GENRES',
                  'RECENT_KEYWORDS',
                ].includes(page),
              ).length || 1,
          } as CSSProperties
        }
      >
        {report.pages.includes('READING_PATTERN') && (
          <ReportChart
            title="월별 독서 기록"
            kind="line"
            data={report.readingPattern.monthly.map((point) => ({
              name: point.month,
              value: point.count,
            }))}
            valueLabel="읽은 책"
          />
        )}
        {report.pages.includes('EMOTION_VOLUME') && (
          <ReportChart
            title="책에 남은 감정"
            data={report.emotionVolume.map((point) => ({ name: point.name, value: point.count }))}
          />
        )}
        {report.pages.includes('FAVORITE_GENRES') && (
          <ReportChart
            title="나의 장르 지도"
            kind="doughnut"
            data={report.favoriteGenres.map((point) => ({ name: point.name, value: point.count }))}
          />
        )}
        {report.pages.includes('RECENT_KEYWORDS') && (
          <ReportChart
            title="자주 남긴 해시태그"
            data={report.recentKeywords.map((point) => ({ name: point.name, value: point.count }))}
          />
        )}
      </div>
      {report.aiComment && <p className="report-summary">{report.aiComment}</p>}
    </>
  );
}
export function ApiBookReport({ id }: { id: number }) {
  const q = useRemoteData((signal) => booksApi.report(id, signal), [id]);
  return q.data ? <BookReportView report={q.data} /> : <ApiStatus {...q} />;
}
export function ApiUserReport({ id }: { id: number }) {
  const { t } = useLanguage();
  const q = useRemoteData((signal) => usersApi.report(id, signal), [id]);
  if (!q.loading && !q.error && q.data === undefined)
    return (
      <EmptyState
        title={t('조금 더 기록하면 취향이 보여요')}
        description={t('공개 리뷰가 5개 이상 쌓이면 독서 리포트가 열려요.')}
      />
    );
  return q.data ? <UserReportView report={q.data} /> : <ApiStatus {...q} />;
}
export default function Reports({ id, kind }: { id: number; kind: 'book' | 'user' }) {
  return kind === 'book' ? <ApiBookReport id={id} /> : <ApiUserReport id={id} />;
}
