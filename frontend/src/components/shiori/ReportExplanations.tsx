import type { BookReportResponse, UserReportResponse } from '@/api/contracts';
import type { CSSProperties, ReactNode } from 'react';
import { useLanguage } from '@/i18n/LanguageProvider';
import { ReportDetails, ReportSummary, type ReportExplanation } from './ReportDetails';
import { ReportChart } from './ReportChart';

function BookCharts({ children, expanded = false }: { children: ReactNode; expanded?: boolean }) {
  return (
    <div
      className={
        'report-grid chartjs-report-grid report-row book-report-page-charts' +
        (expanded ? ' book-report-wide-chart' : '')
      }
      style={{ '--report-columns': expanded ? 1 : 4 } as CSSProperties}
    >
      {children}
    </div>
  );
}

export function BookReportExplanations({ report }: { report: BookReportResponse }) {
  const { t } = useLanguage();
  const readers = report.readerAnalysis,
    emotions = report.emotionAnalysis,
    reaction = report.readerReaction;
  const options: ReportExplanation[] = [];
  if (report.pages.includes('AI_SUMMARY'))
    options.push({
      key: 'AI_SUMMARY',
      label: 'AI 요약',
      title: 'AI 요약',
      hideTitle: true,
      content: (
        <ReportSummary
          text={report.aiSummary}
          pendingMessage="AI 요약이 준비되면 이곳에 표시돼요. 통계는 다른 리포트 항목에서 먼저 확인할 수 있어요."
        />
      ),
    });
  if (readers)
    options.push({
      key: 'READER_ANALYSIS',
      label: '독자',
      title: '누가 이 책을 읽었나요',
      content: (
        <>
          <BookCharts>
            <ReportChart
              title="독자의 연령대"
              data={readers.ageGroups.map((point) => ({ name: point.label, value: point.count }))}
              valueLabel="독자 수"
            />
            <ReportChart
              title="독자의 성별"
              kind="doughnut"
              data={readers.genders.map((point) => ({ name: point.label, value: point.count }))}
              valueLabel="독자 수"
            />
          </BookCharts>
          {report.insights?.READER_ANALYSIS && <p>{report.insights?.READER_ANALYSIS}</p>}
          <p>
            {t('분석에 포함된 독자')}{' '}
            <strong>
              {readers.sampleSize}
              {t('명')}
            </strong>{' '}
            · {t('연령대와 성별은 공개된 독자 정보를 기준으로 해요.')}
          </p>
          {!!readers.primaryGroups.length && (
            <ul>
              {readers.primaryGroups.map((group, i) => (
                <li key={i}>
                  {t(group.ageGroup)} · {t(group.gender)} {group.count}
                  {t('명')}
                </li>
              ))}
            </ul>
          )}
        </>
      ),
    });
  if (emotions)
    options.push({
      key: 'EMOTION_ANALYSIS',
      label: '감정',
      title: '책을 읽고 어떤 감정이 남았나요',
      content: (
        <>
          <BookCharts expanded>
            <ReportChart
              title="책을 읽고 남은 감정"
              expanded
              data={emotions.emotions.map((point) => ({ name: point.name, value: point.score }))}
            />
          </BookCharts>
          {report.insights?.EMOTION_ANALYSIS && <p>{report.insights?.EMOTION_ANALYSIS}</p>}
          <p>
            {t('감정 분석 리뷰')}{' '}
            <strong>
              {emotions.reviewSample}
              {t('개')}
            </strong>{' '}
            ·{' '}
            {t(
              emotions.includesAiScore
                ? '독자의 감정 선택과 AI 분석을 함께 반영해요.'
                : '독자가 공개 리뷰에 남긴 감정 선택을 반영해요.',
            )}
          </p>
          {!!emotions.topEmotions.length && (
            <ul>
              {emotions.topEmotions.map((point) => (
                <li key={point.id}>
                  {t(point.name)} · {point.score.toFixed(2)}
                </li>
              ))}
            </ul>
          )}
        </>
      ),
    });
  if (reaction)
    options.push({
      key: 'READER_REACTION',
      label: '반응',
      title: '독자들이 남긴 평가와 이야기',
      content: (
        <>
          <BookCharts expanded>
            <ReportChart
              title="독자의 반응"
              expanded
              data={reaction.ratingDistribution.map((point) => ({
                name: String(point.score),
                value: point.count,
              }))}
            />
          </BookCharts>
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
          {report.insights?.READER_REACTION && <p>{report.insights?.READER_REACTION}</p>}
          <p>
            {t('평균 별점')}{' '}
            <strong>
              {reaction.averageRating === null ? '—' : reaction.averageRating.toFixed(2)} / 10
            </strong>{' '}
            · {t('평점')} {reaction.ratingCount}
            {t('개')} · {t('리뷰')} {reaction.reviewCount}
            {t('개')} · {t('찜')} {reaction.wishCount}
            {t('개')}
          </p>
          {!!reaction.topHashtags.length && (
            <ul>
              {reaction.topHashtags.map((tag) => (
                <li key={tag.id}>
                  #{tag.name} · {tag.count}
                </li>
              ))}
            </ul>
          )}
        </>
      ),
    });
  const pages = [...new Set(report.pages)].flatMap((key) =>
    options.filter((page) => page.key === key),
  );
  return (
    <ReportDetails
      pages={pages}
      generatedAt={report.generatedAt}
      expiresAt={report.expiresAt}
      navigation="report"
    />
  );
}

export function UserReportExplanations({ report }: { report: UserReportResponse }) {
  const { t } = useLanguage();
  const monthly = report.readingPattern.monthly;
  const readCount = monthly.reduce((sum, point) => sum + point.count, 0);
  const options: ReportExplanation[] = [
    {
      key: 'READING_PATTERN',
      label: '독서 흐름',
      title: '읽음 기록으로 살펴보는 독서 흐름',
      content: (
        <>
          <p>
            {t('집계 기간')} {monthly[0]?.month ?? '—'} ~ {monthly.at(-1)?.month ?? '—'} ·{' '}
            {t('읽음 등록')}{' '}
            <strong>
              {readCount}
              {t('권')}
            </strong>
          </p>
          <p>{t('월별 기록은 읽음 등록을 기준으로 해요. 공개 리뷰 수와는 다른 통계예요.')}</p>
        </>
      ),
    },
    {
      key: 'EMOTION_VOLUME',
      label: '감정',
      title: '공개 리뷰에 자주 남긴 감정',
      content: (
        <>
          <p>
            {t(
              '감정은 공개 리뷰에서 선택한 횟수로 집계해요. 한 리뷰에서 여러 감정을 선택할 수 있어요.',
            )}
          </p>
          <ul>
            {report.emotionVolume.map((point) => (
              <li key={point.id}>
                {t(point.name)} · {point.count}
                {t('회')}
              </li>
            ))}
          </ul>
        </>
      ),
    },
    {
      key: 'FAVORITE_GENRES',
      label: '장르',
      title: '기록을 통해 만난 나의 장르',
      content: (
        <>
          <p>
            {t('공개 리뷰에 기록한 도서의 장르 분포예요. 그래프와 아래 기록 수를 함께 살펴보세요.')}
          </p>
          <ul>
            {report.favoriteGenres.map((point) => (
              <li key={point.id}>
                {t(point.name)} · {point.count}
                {t('개')}
              </li>
            ))}
          </ul>
        </>
      ),
    },
    {
      key: 'RECENT_KEYWORDS',
      label: '키워드',
      title: '최근 리뷰에서 자주 만난 키워드',
      content: (
        <>
          <p>{t('최근 3개월의 공개 리뷰에서 자주 사용한 해시태그를 보여줘요.')}</p>
          {report.recentKeywordFrom && (
            <p>
              {t('집계 시작')}{' '}
              <time dateTime={report.recentKeywordFrom}>
                {report.recentKeywordFrom.slice(0, 10)}
              </time>
            </p>
          )}
          <ul>
            {report.recentKeywords.map((point) => (
              <li key={point.id}>
                #{point.name} · {point.count}
                {t('회')}
              </li>
            ))}
          </ul>
        </>
      ),
    },
  ];
  const pages = report.pages.flatMap((key) => options.filter((page) => page.key === key));
  return (
    <ReportDetails
      pages={pages}
      generatedAt={report.generatedAt}
      expiresAt={report.expiresAt}
      sampleCount={report.reviewSample}
    />
  );
}
