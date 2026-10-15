import { ChevronLeft, ChevronRight } from 'lucide-react';
import { useLanguage } from '@/i18n/LanguageProvider';
import { ReviewPreviewCard, type PreviewReview } from './ReviewPreviewCard';

export const BOOK_REVIEW_PAGE_SIZE = 4;

export function BookReviewPage({
  reviews,
  page,
  total,
  hasNext,
  loading = false,
  onPrevious,
  onNext,
}: {
  reviews: PreviewReview[];
  page: number;
  total?: number;
  hasNext: boolean;
  loading?: boolean;
  onPrevious: () => void;
  onNext: () => void;
}) {
  const { t } = useLanguage();
  return (
    <div className="home-section book-review-shelf" aria-busy={loading}>
      <div className="home-reviews home-review-row book-review-grid">
        {reviews.map((review) => (
          <ReviewPreviewCard key={review.id} review={review} />
        ))}
      </div>
      <nav className="book-review-pagination" aria-label={t('리뷰 페이지')}>
        <button
          className="icon-button"
          aria-label={t('이전 리뷰 페이지')}
          disabled={page === 1 || loading}
          onClick={onPrevious}
        >
          <ChevronLeft size={17} />
        </button>
        <span aria-live="polite" aria-atomic="true">
          {t('페이지')} {page}
          {total !== undefined && ` / ${total}`}
        </span>
        <button
          className="icon-button"
          aria-label={t('다음 리뷰 페이지')}
          disabled={!hasNext || loading}
          onClick={onNext}
        >
          <ChevronRight size={17} />
        </button>
      </nav>
    </div>
  );
}
