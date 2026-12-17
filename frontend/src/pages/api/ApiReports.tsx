import type { BookReportResponse, UserReportResponse } from '@/api/contracts';
import { booksApi, usersApi } from '@/api/services';
import { ReportDetails, ReportSummary } from '@/components/shiori/ReportDetails';
import { RefreshCw, LoaderCircle } from 'lucide-react';
import { EmptyState } from '@/components/shiori';
import {
  bookReportAvailability,
  BOOK_REPORT_TABS,
  USER_REPORT_TABS,
} from '@/components/shiori/reportAvailability';
import {
  BookReportExplanations,
  UserReportExplanations,
} from '@/components/shiori/ReportExplanations';
import { useLanguage } from '@/i18n/LanguageProvider';
import { useReportData } from './useReportData';

const bookSummaryPending = (report: BookReportResponse) =>
  bookReportAvailability(report).any && !report.aiSummary?.trim();
const userSummaryPending = (report: UserReportResponse) =>
  report.reviewSample >= 5 && !report.aiComment?.trim();

function ReportRefresh({
  pending,
  refreshing,
  error,
  retry,
}: {
  pending: boolean;
  refreshing: boolean;
  error: string;
  retry: () => void;
}) {
  const { t } = useLanguage();
  return (
    <div className="report-refresh-controls">
      <p role={error ? 'alert' : 'status'}>
        {error
          ? t('최신 리포트를 불러오지 못했어요. 현재 내용을 유지하고 있어요.')
          : refreshing && !pending
            ? t('리포트를 새로 확인하고 있어요.')
            : ''}
      </p>
      <button type="button" onClick={retry} disabled={refreshing}>
        <RefreshCw size={14} aria-hidden="true" />
        {t('리포트 새로고침')}
      </button>
    </div>
  );
}

export function BookReportView({ report }: { report: BookReportResponse }) {
  return <BookReportExplanations key={report.bookId} report={report} />;
}
export function UserReportView({ report }: { report: UserReportResponse }) {
  return <UserReportExplanations report={report} />;
}
function ReportPlaceholder({
  kind,
  loading,
  error,
  retry,
}: {
  kind: 'book' | 'user';
  loading: boolean;
  error: string;
  retry: () => void;
}) {
  const { t } = useLanguage();
  const tabs = kind === 'book' ? BOOK_REPORT_TABS : USER_REPORT_TABS;
  const message = error
    ? 'AI 요약을 불러오지 못했어요. 다시 불러오기를 눌러주세요.'
    : loading
      ? 'AI 요약을 불러오고 있어요.'
      : kind === 'user'
        ? '공개 리뷰가 5개 이상 쌓이면 독서 리포트가 열려요.'
        : 'AI 요약을 만들기 위한 독서 기록을 모으고 있어요.';
  return (
    <ReportDetails
      title={kind === 'book' ? '도서 리포트' : '나의 독서 리포트'}
      navigation="report"
      pages={tabs.map(([key, label]) => ({
        key,
        label,
        title: label,
        hideTitle: key === 'AI_SUMMARY',
        loading: key === 'AI_SUMMARY' && loading,
        content:
          key === 'AI_SUMMARY' ? (
            <ReportSummary
              text={null}
              loading={loading}
              collecting={!loading && !error}
              error={!!error}
              pendingMessage={message}
              retry={retry}
            />
          ) : (
            <div className="report-collecting">
              {loading ? (
                <div className="report-summary-pending" role="status">
                  <LoaderCircle className="report-summary-spinner" size={22} aria-hidden="true" />
                  {t('리포트를 불러오고 있어요.')}
                </div>
              ) : error ? (
                <div role="alert">
                  <p>{t('리포트를 불러오지 못했어요.')}</p>
                  <button type="button" className="secondary" onClick={retry}>
                    {t('다시 불러오기')}
                  </button>
                </div>
              ) : (
                <EmptyState
                  title={t('데이터 수집 중')}
                  description={t(
                    kind === 'user'
                      ? '공개 리뷰가 5개 이상 쌓이면 독서 리포트가 열려요.'
                      : '분석에 필요한 독서 기록을 모으고 있어요.',
                  )}
                />
              )}
            </div>
          ),
      }))}
    />
  );
}
export function ApiBookReport({ id }: { id: number }) {
  const q = useReportData(id, booksApi.report, bookSummaryPending, 'book');
  return q.data ? (
    <>
      <ReportRefresh {...q} />
      <BookReportView report={q.data} />
    </>
  ) : (
    <ReportPlaceholder kind="book" {...q} />
  );
}
export function ApiUserReport({ id }: { id: number }) {
  const q = useReportData(id, usersApi.report, userSummaryPending, 'user');
  return q.data ? (
    <>
      <ReportRefresh {...q} />
      <UserReportView report={q.data} />
    </>
  ) : (
    <ReportPlaceholder kind="user" {...q} />
  );
}
export default function Reports({ id, kind }: { id: number; kind: 'book' | 'user' }) {
  return kind === 'book' ? <ApiBookReport id={id} /> : <ApiUserReport id={id} />;
}
