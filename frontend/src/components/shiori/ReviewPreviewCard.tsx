import { useLanguage } from '@/i18n/LanguageProvider';
import { useApp } from '@/state/AppContext';
import type { Book } from '@/types/domain';
import { BookOpen, Star } from 'lucide-react';
import { Avatar, Cover } from './index';

export type PreviewReview = {
  id: number;
  title: string;
  book: Book | null;
  author: string;
  userId: number;
  rating: number | null;
  likes: number;
};
export function ReviewPreviewCard({ review }: { review: PreviewReview }) {
  const a = useApp(),
    { t } = useLanguage();
  return (
    <article className="review-card review-preview-card">
      <button
        className="curation-review-photo"
        onClick={() => a.nav('/reviews/' + review.id)}
        aria-label={review.title}
      >
        {review.book ? (
          <Cover book={review.book} />
        ) : (
          <div className="review-image-placeholder">
            <BookOpen aria-hidden="true" />
          </div>
        )}
      </button>
      <div className="review-card-content">
        <button className="review-title" onClick={() => a.nav('/reviews/' + review.id)}>
          <h3>{review.title}</h3>
        </button>
        {review.book && (
          <button className="preview-book-title" onClick={() => a.nav('/books/' + review.book!.id)}>
            {review.book.title}
            <small>{review.book.author}</small>
          </button>
        )}
        <div className="preview-review-meta">
          <button className="author-line" onClick={() => a.nav('/users/' + review.userId)}>
            <Avatar name={review.author} />
            <span>{review.author}</span>
          </button>
          {review.rating !== null && (
            <span className="preview-rating">
              <Star size={13} aria-hidden="true" />
              {review.rating} / 10
            </span>
          )}
        </div>
        <small className="preview-likes">
          {t('좋아요')} {review.likes}
        </small>
      </div>
    </article>
  );
}
