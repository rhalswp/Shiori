import { GENRES, MOODS } from '@/data';
import { ReportChart } from './ReportChart';

export function Report({ index = 0, personal = false }: { index?: number; personal?: boolean }) {
  const titles = personal
    ? ['월별 독서 기록', '책에 남은 감정', '나의 장르 지도', '자주 남긴 해시태그']
    : ['독자의 연령대', '독자의 성별', '책을 읽고 남은 감정'];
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
        : MOODS;
  const values =
    personal && index === 0
      ? [3, 5, 2, 6, 4, 6]
      : labels.map((_, i) => [28, 38, 17, 10, 7, 12][i % 6]);
  return (
    <ReportChart
      title={titles[index]}
      data={labels.map((name, i) => ({ name, value: values[i] }))}
      kind={
        personal
          ? index === 0
            ? 'line'
            : index === 2
              ? 'doughnut'
              : 'bar'
          : index === 1
            ? 'doughnut'
            : 'bar'
      }
      sample
      valueLabel={personal ? '읽은 책' : '독자 수'}
    />
  );
}
