import { useLanguage } from '@/i18n/LanguageProvider';
import { ChevronLeft, ChevronRight } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { ChipGroup, EmptyState, SectionHead } from './index';
import { ReviewPreviewCard, type PreviewReview } from './ReviewPreviewCard';
export function CurationRow({
  kind,
  choices,
  selected,
  onSelect,
  onMore,
  reviews,
  loading = false,
  error = '',
  retry,
}: {
  kind: '장르' | '감정';
  choices: string[];
  selected: string;
  onSelect: (name: string) => void;
  onMore: () => void;
  reviews: PreviewReview[];
  loading?: boolean;
  error?: string;
  retry?: () => void;
}) {
  const { t } = useLanguage(),
    track = useRef<HTMLDivElement>(null),
    [edges, setEdges] = useState({ start: true, end: false });
  function measure() {
    const el = track.current;
    if (el)
      setEdges({
        start: el.scrollLeft < 2,
        end: el.scrollLeft + el.clientWidth >= el.scrollWidth - 2,
      });
  }
  useEffect(() => {
    const el = track.current;
    if (!el) return;
    el.scrollLeft = 0;
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(el);
    return () => observer.disconnect();
  }, [selected, reviews, loading, error]);
  function move(direction: number) {
    const el = track.current;
    if (el) el.scrollBy({ left: direction * el.clientWidth, behavior: 'smooth' });
  }
  return (
    <section className="curation-row" aria-label={t(kind + ' 리뷰 큐레이션')}>
      <SectionHead
        title={t(kind)}
        onMore={onMore}
        moreLabel="더보기"
        moreAriaLabel={kind + ' 리뷰 더보기'}
      />
      <ChipGroup values={choices} selected={[selected]} onToggle={onSelect} />
      {loading ? (
        <div className="curation-loading" role="status">
          {t('화면을 불러오는 중이에요.')}
        </div>
      ) : error ? (
        <EmptyState
          title={t('데이터를 불러오지 못했어요')}
          description={t(error)}
          action={
            retry && (
              <button className="secondary" onClick={retry}>
                {t('다시 불러오기')}
              </button>
            )
          }
        />
      ) : !reviews.length ? (
        <EmptyState
          title={t('새로운 리뷰를 기다리는 중이에요')}
          description={t('다른 장르나 감정을 골라보세요.')}
        />
      ) : (
        <div className="curation-carousel">
          <button
            className="curation-arrow"
            aria-label={t(kind + ' 이전 리뷰')}
            disabled={edges.start}
            onClick={() => move(-1)}
          >
            <ChevronLeft size={20} />
          </button>
          <div className="curation-track" ref={track} onScroll={measure}>
            {reviews.map((r) => (
              <ReviewPreviewCard key={r.id} review={r} />
            ))}
          </div>
          <button
            className="curation-arrow"
            aria-label={t(kind + ' 다음 리뷰')}
            disabled={edges.end}
            onClick={() => move(1)}
          >
            <ChevronRight size={20} />
          </button>
        </div>
      )}
    </section>
  );
}
