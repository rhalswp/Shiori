import type { BookReportResponse, UserReportResponse } from '@/api/contracts';
import { useLanguage } from '@/i18n/LanguageProvider';
import { ReportDetails, ReportSummary, type ReportExplanation } from './ReportDetails';
import { ReportChart } from './ReportChart';
import { FeaturedReportStats, KeywordReportStats } from './UserReportStats';
import {
  ReaderReportStats,
  EmotionReportStats,
  ReactionReportStats,
  ReportCollecting,
} from './BookReportStats';
import { bookReportAvailability } from './reportAvailability';

export function BookReportExplanations({
  report,
  sample = false,
}: {
  report: BookReportResponse;
  sample?: boolean;
}) {
  const { t } = useLanguage();
  const available = bookReportAvailability(report);
  const pending = available.any && !report.aiSummary?.trim();
  const pages: ReportExplanation[] = [
    {
      key: 'AI_SUMMARY',
      label: 'AI 요약',
      title: 'AI 요약',
      hideTitle: true,
      loading: pending,
      content: (
        <ReportSummary
          sample={sample}
          text={report.aiSummary}
          loading={pending}
          collecting={!available.any && !report.aiSummary?.trim()}
          pendingMessage={
            available.any
              ? 'AI 요약을 준비 중이에요. 준비되면 이곳에 표시돼요.'
              : 'AI 요약을 만들기 위한 독서 기록을 모으고 있어요.'
          }
        />
      ),
    },
    {
      key: 'READER_ANALYSIS',
      label: '독자 분석',
      title: '누가 이 책을 읽었나요',
      content: available.readers ? (
        <ReaderReportStats report={report} />
      ) : (
        <>
          <ReportCollecting description="읽음 등록 독자가 5명 이상이면 연령대와 성별 분석을 볼 수 있어요." />
          {report.readerAnalysis && (
            <p className="report-sample-note">
              {t('읽음 등록 독자')} {report.readerAnalysis.sampleSize}
              {t('명')} · {t('읽음 등록 기준 · AI 계정 제외')}
            </p>
          )}
        </>
      ),
    },
    {
      key: 'EMOTION_ANALYSIS',
      label: '감정 분석',
      title: '책을 읽고 어떤 감정이 남았나요',
      content: <EmotionReportStats report={report} />,
    },
    {
      key: 'READER_REACTION',
      label: '독자 반응',
      title: '독자들이 남긴 평가와 이야기',
      content: <ReactionReportStats report={report} />,
    },
  ];
  return (
    <ReportDetails
      pages={pages}
      generatedAt={report.generatedAt}
      expiresAt={report.expiresAt}
      navigation="report"
      sample={sample}
    />
  );
}

export function UserReportExplanations({ report }: { report: UserReportResponse }) {
  const { t } = useLanguage();
  const monthly = report.readingPattern.monthly;
  const total = monthly.reduce((sum, x) => sum + x.count, 0);
  const hasStatistics = report.reviewSample >= 5 && !report.pages.includes('DATA_COLLECTING');
  const options: ReportExplanation[] = [
    {
      key: 'AI_SUMMARY',
      loading: hasStatistics && !report.aiComment?.trim(),
      label: 'AI 요약',
      title: 'AI 요약',
      hideTitle: true,
      content: (
        <ReportSummary
          text={hasStatistics ? report.aiComment : null}
          collecting={!hasStatistics}
          loading={hasStatistics && !report.aiComment?.trim()}
          pendingMessage={
            hasStatistics
              ? 'AI 요약을 준비 중이에요. 준비되면 이곳에 표시돼요.'
              : '공개 리뷰가 5개 이상 쌓이면 독서 리포트가 열려요.'
          }
        />
      ),
    },
    {
      key: 'READING_PATTERN',
      label: '독서 흐름',
      title: '읽음 기록으로 살펴보는 독서 흐름',
      content:
        !hasStatistics || !monthly.length ? (
          <ReportCollecting description="읽음 기록이 모이면 월별 독서 흐름을 볼 수 있어요." />
        ) : (
          <>
            <p className="report-sample-note">
              {t('집계 기간')} {monthly[0]?.month ?? '—'} ~ {monthly.at(-1)?.month ?? '—'} ·{' '}
              {t('읽음 등록')}{' '}
              <strong>
                {total}
                {t('권')}
              </strong>
            </p>
            <ReportChart
              title="월별 독서 기록"
              expanded
              data={monthly.map((x) => ({ name: x.month, value: x.count }))}
              valueLabel="읽음 등록"
              valueUnit="권"
            />
            <p className="report-sample-note">
              {t('월별 기록은 읽음 등록을 기준으로 해요. 공개 리뷰 수와는 다른 통계예요.')}
            </p>
          </>
        ),
    },
    {
      key: 'EMOTION_VOLUME',
      label: '감정',
      title: '공개 리뷰에 자주 남긴 감정',
      content:
        !hasStatistics || !report.emotionVolume.length ? (
          <ReportCollecting description="공개 리뷰의 감정 선택이 모이면 자주 남긴 감정을 볼 수 있어요." />
        ) : (
          <>
            <FeaturedReportStats label="책에 남은 감정" items={report.emotionVolume} />
            <p className="report-sample-note">
              {t(
                '감정은 공개 리뷰에서 선택한 횟수로 집계해요. 한 리뷰에서 여러 감정을 선택할 수 있어요.',
              )}
            </p>
          </>
        ),
    },
    {
      key: 'FAVORITE_GENRES',
      label: '장르',
      title: '기록을 통해 만난 나의 장르',
      content:
        !hasStatistics || !report.favoriteGenres.length ? (
          <ReportCollecting description="공개 리뷰가 모이면 기록한 도서의 장르를 볼 수 있어요." />
        ) : (
          <>
            <FeaturedReportStats label="나의 장르 지도" items={report.favoriteGenres} unit="개" />
            <p className="report-sample-note">
              {t('공개 리뷰에 기록한 도서의 장르 분포예요. 기록 수와 비율을 함께 보여드려요.')}
            </p>
          </>
        ),
    },
    {
      key: 'RECENT_KEYWORDS',
      label: '키워드',
      title: '최근 리뷰에서 자주 만난 키워드',
      content:
        !hasStatistics || !report.recentKeywords.length ? (
          <ReportCollecting description="최근 공개 리뷰의 해시태그가 모이면 키워드를 볼 수 있어요." />
        ) : (
          <>
            {report.recentKeywordFrom && (
              <p className="report-sample-note">
                {t('집계 시작')}{' '}
                <time dateTime={report.recentKeywordFrom}>
                  {report.recentKeywordFrom.slice(0, 10)}
                </time>
              </p>
            )}
            <KeywordReportStats items={report.recentKeywords} />
            <p className="report-sample-note">
              {t('최근 3개월의 공개 리뷰에서 자주 사용한 해시태그를 보여줘요.')}
            </p>
          </>
        ),
    },
  ];
  const pages = options;
  return (
    <ReportDetails
      pages={pages}
      title="나의 독서 리포트"
      navigation="report"
      generatedAt={report.generatedAt}
      expiresAt={report.expiresAt}
      sampleCount={report.reviewSample}
    />
  );
}
