import { GENRES, MOODS } from '@/data';
import { ReportSummary, ReportDetails } from './ReportDetails';
import { useLanguage } from '@/i18n/LanguageProvider';
import { ReportChart } from './ReportChart';
import { FeaturedReportStats, KeywordReportStats } from './UserReportStats';
import { reportChartHeight } from './reportLayout';
import { BookReportExplanations } from './ReportExplanations';

export function Report({ index = 0, personal = false }: { index?: number; personal?: boolean }) {
  const titles = personal
    ? ['월별 독서 기록', '책에 남은 감정', '나의 장르 지도', '자주 남긴 해시태그']
    : ['독자의 연령대', '독자의 성별', '책을 읽고 남은 감정', '독자의 반응'];
  const labels = personal
    ? index === 0
      ? ['5월', '6월', '7월', '8월', '9월', '10월']
      : index === 1
        ? MOODS
        : index === 2
          ? GENRES.slice(0, 5)
          : ['책리뷰', '인생책', '문장수집', '주말독서']
    : index === 0
      ? ['10대', '20대', '30대', '40대', '50대+']
      : index === 1
        ? ['여성', '남성', '미공개']
        : index === 2
          ? MOODS
          : Array.from({ length: 10 }, (_, i) => String(i + 1));
  const values =
    personal && index === 0
      ? [3, 5, 2, 6, 4, 6]
      : labels.map((_, i) => [28, 38, 17, 10, 7, 12][i % 6]);
  return (
    <ReportChart
      title={titles[index]}
      data={labels.map((name, i) => ({ name, value: values[i] }))}
      kind={'bar'}
      sample
      expanded
      horizontal={personal ? index !== 0 : index !== 3}
      height={!personal && index === 3 ? reportChartHeight(MOODS.length) : undefined}
      valueLabel={personal ? '읽은 책' : '독자 수'}
    />
  );
}

export function DemoReportSummary() {
  const { t } = useLanguage();
  return (
    <ReportSummary
      sample
      text={t(
        '샘플 기록을 통해 독서 흐름과 자주 만난 감정·장르를 살펴보세요. 실제 리포트에서는 서버가 생성한 AI 요약을 표시해요.',
      )}
    />
  );
}
export function DemoBookReport() {
  const { t } = useLanguage();
  return (
    <BookReportExplanations
      sample
      report={{
        bookId: 0,
        bookTitle: '샘플 도서',
        bookAuthor: '샘플 작가',
        pages: ['AI_SUMMARY', 'READER_ANALYSIS', 'EMOTION_ANALYSIS', 'READER_REACTION'],
        aiSummary: t(
          '샘플 기록을 통해 독서 흐름과 자주 만난 감정·장르를 살펴보세요. 실제 리포트에서는 서버가 생성한 AI 요약을 표시해요.',
        ),
        readerAnalysis: {
          sampleSize: 100,
          ageGroups: ['10대', '20대', '30대', '40대', '50대+'].map((label, i) => ({
            label,
            count: [28, 38, 17, 10, 7][i],
            ratio: [28, 38, 17, 10, 7][i] / 100,
          })),
          genders: [
            { label: 'FEMALE', count: 60, ratio: 0.6 },
            { label: 'MALE', count: 35, ratio: 0.35 },
            { label: 'NONE', count: 5, ratio: 0.05 },
          ],
          ageGenderGroups: [],
          primaryGroups: [],
        },
        emotionAnalysis: {
          reviewSample: 30,
          includesAiScore: true,
          emotions: MOODS.map((name, i) => ({
            id: i + 1,
            name,
            score: [0.8, 0.6, 0.4, 0.3, 0.2, 0.1][i % 6],
          })),
          topEmotions: [],
        },
        readerReaction: {
          averageRating: 8.4,
          ratingCount: 30,
          reviewCount: 30,
          aiReviewCount: 1,
          likeCount: 17,
          wishCount: 12,
          ratingDistribution: Array.from({ length: 10 }, (_, i) => ({
            score: i + 1,
            count: [0, 0, 0, 0, 1, 2, 3, 7, 8, 9][i],
          })),
          topHashtags: [
            { id: 1, name: '인생책', count: 12 },
            { id: 2, name: '문장수집', count: 8 },
          ],
        },
        insights: {
          AI_SUMMARY: '',
          READER_ANALYSIS: '',
          EMOTION_ANALYSIS: '',
          READER_REACTION: '',
          DATA_COLLECTING: '',
        },
        generatedAt: '',
        expiresAt: '',
      }}
    />
  );
}

export function DemoReportDetails({ personal = false }: { personal?: boolean }) {
  const { t } = useLanguage();
  const labels = personal ? ['독서 흐름', '감정', '장르', '키워드'] : ['독자', '감정'];
  const descriptions = personal
    ? [
        '월별 기록은 읽음 등록을 기준으로 해요. 공개 리뷰 수와는 다른 통계예요.',
        '감정은 공개 리뷰에서 선택한 횟수로 집계해요. 한 리뷰에서 여러 감정을 선택할 수 있어요.',
        '공개 리뷰에 기록한 도서의 장르 분포예요. 그래프와 아래 기록 수를 함께 살펴보세요.',
        '최근 3개월의 공개 리뷰에서 자주 사용한 해시태그를 보여줘요.',
      ]
    : [
        '연령대와 성별은 공개된 독자 정보를 기준으로 해요.',
        '독자가 공개 리뷰에 남긴 감정 선택을 반영해요.',
      ];
  return (
    <ReportDetails
      sample
      pages={labels.map((label, index) => ({
        key: label,
        label,
        title: label,
        content: <p>{t(descriptions[index])}</p>,
      }))}
    />
  );
}

export function DemoUserReport() {
  const { t } = useLanguage();
  const labels = ['독서 흐름', '감정', '장르', '키워드'];
  return (
    <ReportDetails
      sample
      title="나의 독서 리포트"
      navigation="report"
      pages={[
        {
          key: 'AI_SUMMARY',
          label: 'AI 요약',
          title: 'AI 요약',
          hideTitle: true,
          content: <DemoReportSummary />,
        },
        ...labels.map((label, index) => ({
          key: label,
          label,
          title: label,
          content: (
            <>
              {index === 0 ? (
                <Report personal index={index} />
              ) : index === 1 ? (
                <FeaturedReportStats
                  label="책에 남은 감정"
                  items={MOODS.map((name, i) => ({
                    id: i,
                    name,
                    count: [28, 38, 17, 10, 7, 12][i % 6],
                  }))}
                />
              ) : index === 2 ? (
                <FeaturedReportStats
                  label="나의 장르 지도"
                  unit="개"
                  items={GENRES.slice(0, 5).map((name, i) => ({
                    id: i,
                    name,
                    count: [28, 38, 17, 10, 7][i],
                    ratio: [28, 38, 17, 10, 7][i] / 100,
                  }))}
                />
              ) : (
                <KeywordReportStats
                  items={['책리뷰', '인생책', '문장수집', '주말독서'].map((name, i) => ({
                    id: i,
                    name,
                    count: [28, 38, 17, 10][i],
                  }))}
                />
              )}
              <p>{t('화면 구성을 확인하기 위한 샘플 리포트입니다.')}</p>
            </>
          ),
        })),
      ]}
    />
  );
}
