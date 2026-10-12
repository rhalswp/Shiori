import type { ReactNode } from 'react';
import { useLanguage } from '@/i18n/LanguageProvider';

export function CatalogResultCard({
  title,
  image,
  summary,
  author,
  bookTitle,
  onOpen,
  children,
}: {
  title: string;
  image?: string | null;
  summary?: string;
  author?: string;
  bookTitle?: string;
  onOpen: () => void;
  children?: ReactNode;
}) {
  const { t } = useLanguage();
  return (
    <article className="review-card catalog-result-card">
      {image && (
        <button className="catalog-result-photo" onClick={onOpen} aria-label={t(title)}>
          <img src={image} alt="" loading="lazy" />
        </button>
      )}
      <div className="catalog-result-content">
        <button className="review-title catalog-result-title" onClick={onOpen}>
          <h3>{t(title)}</h3>
        </button>
        {summary && <p className="catalog-result-summary">{summary}</p>}
        {(author || bookTitle) && (
          <div className="catalog-result-meta">
            {author && <p>{author}</p>}
            {bookTitle && <p>{t(bookTitle)}</p>}
          </div>
        )}
        {children && <div className="catalog-result-actions">{children}</div>}
      </div>
    </article>
  );
}
