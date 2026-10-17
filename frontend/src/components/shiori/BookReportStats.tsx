import { useState, type ComponentProps } from 'react';
import type { BookReportResponse } from '@/api/contracts';
import { EmptyState } from '@/components/shiori';
import { useLanguage } from '@/i18n/LanguageProvider';
import { bookEmotionData, bookReportAvailability } from './reportAvailability';
import { FeaturedReportStats } from './UserReportStats';
import { ReportChart } from './ReportChart';

const genderLabel = (value: string) =>
  (({ MALE: '남성', FEMALE: '여성', NONE: '성별 미선택' }) as Record<string, string>)[value] ??
  value;

export function ReportCollecting({ description }: { description: string }) {
  const { t } = useLanguage();
  return (
    <div className="report-collecting">
      <EmptyState title={t('데이터 수집 중')} description={t(description)} />
    </div>
  );
}

// The same top-three cards and three-column detail list used in My Page.
function BookStats({ label, ...props }: ComponentProps<typeof FeaturedReportStats>) {
  const { t } = useLanguage();
  return (
    <div className="book-report-stat">
      <h5>{t(label)}</h5>
      <FeaturedReportStats label={label} {...props} />
    </div>
  );
}

export function ReaderReportStats({ report }: { report: BookReportResponse }) {
  const { t } = useLanguage();
  const r = report.readerAnalysis!;
  return (
    <>
      <p className="report-sample-note">
        {t('분석에 포함된 독자')} {r.sampleSize}
        {t('명')} · {t('읽음 등록 기준 · AI 계정 제외')}
      </p>
      <BookStats
        label="독자의 연령대"
        unit="명"
        items={r.ageGroups.map((x, id) => ({ id, name: x.label, count: x.count, ratio: x.ratio }))}
      />
      {r.genders.length ? (
        <BookStats
          label="독자의 성별"
          unit="명"
          items={r.genders.map((x, id) => ({
            id,
            name: genderLabel(x.label),
            count: x.count,
            ratio: x.ratio,
          }))}
        />
      ) : (
        <ReportCollecting description="성별 분석을 위한 독서 기록을 모으고 있어요." />
      )}
      {!!r.ageGenderGroups.length && (
        <BookStats
          label="연령 × 성별 인원"
          unit="명"
          items={r.ageGenderGroups.map((x, id) => ({
            id,
            name: t(x.ageGroup) + ' · ' + t(genderLabel(x.gender)),
            count: x.count,
            ratio: x.ratio,
          }))}
        />
      )}
      {report.insights?.READER_ANALYSIS && (
        <p className="report-server-insight">{report.insights.READER_ANALYSIS}</p>
      )}
    </>
  );
}

export function EmotionReportStats({ report }: { report: BookReportResponse }) {
  const { t } = useLanguage();
  const e = report.emotionAnalysis;
  const { source, emotions } = bookEmotionData(e);
  if (!e || !source)
    return (
      <ReportCollecting description="AI 감정 분석이나 독자 리뷰가 준비되면 감정 점수를 볼 수 있어요." />
    );
  const labels = {
    ai: 'AI 예상 감정 점수',
    mixed: 'AI·독자 반응 종합 점수',
    readers: '독자 감정 선택 비율',
  };
  const origin = {
    ai: 'AI만 반영',
    mixed: 'AI와 독자 리뷰 반영',
    readers: '독자 리뷰만 반영',
  };
  const fallback = {
    ai: '실제 독자 리뷰가 없어 도서 정보에 기반한 AI 예상 감정 점수만 표시해요.',
    mixed: 'AI 초기 점수와 실제 독자 리뷰의 감정 선택을 함께 반영한 점수예요.',
    readers: '실제 독자 리뷰에서 선택한 감정 비율이에요. 한 리뷰에서 여러 감정을 선택할 수 있어요.',
  };
  // The API explanation replaces the fallback; they are never appended together.
  const explanation = report.insights?.EMOTION_ANALYSIS?.trim();
  return (
    <>
      <p className="report-source-badge">
        <span>{t(labels[source])}</span> · <span>{t(origin[source])}</span>
      </p>
      <p className="report-sample-note">
        {t('실제 독자 리뷰')} {e.reviewSample}
        {t('개')} · {t('감정별 점수 0~100%')}
      </p>
      <BookStats
        label="책을 읽고 남은 감정"
        unit=""
        items={emotions.map((x) => ({
          id: x.id,
          name: x.name,
          count: x.score,
          displayValue: `${Number((x.score * 100).toFixed(1))}%`,
        }))}
      />
      <p className="report-sample-note report-emotion-explanation">
        {explanation || t(fallback[source])}
      </p>
    </>
  );
}

export function ReactionReportStats({ report }: { report: BookReportResponse }) {
  const { t } = useLanguage();
  const r = report.readerReaction;
  const hasReactions = bookReportAvailability(report).reactions;
  const [page, setPage] = useState(0);
  const labels = ['반응 요약', '평점 분포', '해시태그'];
  return (
    <section className="report-reaction-pages" aria-label={t('독자 반응 상세')}>
      <div className="report-reaction-tabs" role="group" aria-label={t('독자 반응 항목')}>
        {labels.map((label, i) => (
          <button key={label} type="button" aria-pressed={page === i} onClick={() => setPage(i)}>
            {t(label)}
          </button>
        ))}
      </div>
      <div className="report-reaction-page">
        {page === 0 &&
          (hasReactions && r ? (
            <>
              <BookStats
                label="독자의 반응"
                sortByCount={false}
                unit="개"
                items={[
                  {
                    id: 0,
                    name: '평균 별점',
                    count: r.averageRating ?? 0,
                    displayValue: r.averageRating === null ? '—' : r.averageRating.toFixed(2),
                    unit: '',
                    detail: '10점 만점',
                  },
                  { id: 1, name: '리뷰', count: r.reviewCount },
                  { id: 2, name: '찜', count: r.wishCount },
                  { id: 3, name: '평점', count: r.ratingCount },
                  { id: 4, name: 'AI 작성 리뷰', count: r.aiReviewCount },
                  { id: 5, name: '좋아요', count: r.likeCount },
                ]}
              />
              {report.insights?.READER_REACTION?.trim() ? (
                <p className="report-server-insight">{report.insights.READER_REACTION}</p>
              ) : (
                <p className="report-sample-note">
                  {r.reviewCount > 0 && r.aiReviewCount === r.reviewCount ? (
                    t('현재 리뷰와 평점에는 AI 초기 리뷰만 포함돼요.')
                  ) : (
                    <>
                      {t('평점')} {r.ratingCount}
                      {t('개')} · {t('AI 작성 리뷰')} {r.aiReviewCount}
                      {t('개')} {t('포함')}
                    </>
                  )}
                </p>
              )}
            </>
          ) : (
            <ReportCollecting description="리뷰·평점·좋아요·찜이 모이면 독자 반응을 볼 수 있어요." />
          ))}
        {page === 1 &&
          (r && r.ratingCount > 0 && r.ratingDistribution.length ? (
            <div className="book-report-rating">
              <ReportChart
                title="평점 분포"
                expanded
                uniformColor
                height={320}
                valueLabel="평점"
                valueUnit="개"
                data={Array.from({ length: 10 }, (_, i) => ({
                  name: String(i + 1),
                  value: r.ratingDistribution.find((bucket) => bucket.score === i + 1)?.count ?? 0,
                }))}
              />
              <p className="report-sample-note">{t('가로축: 평점(1~10점) · 세로축: 평점 수')}</p>
            </div>
          ) : (
            <ReportCollecting description="평점이 등록되면 점수별 분포를 볼 수 있어요." />
          ))}
        {page === 2 &&
          (r && r.topHashtags.length ? (
            <BookStats
              label="자주 남긴 해시태그"
              items={r.topHashtags.map((x) => ({ id: x.id, name: '#' + x.name, count: x.count }))}
            />
          ) : (
            <ReportCollecting description="해시태그가 등록되면 자주 사용한 키워드를 볼 수 있어요." />
          ))}
      </div>
    </section>
  );
}
