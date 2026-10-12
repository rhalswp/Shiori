import type { BestBookResponse } from '@/api/contracts';
import { bookView } from '@/api/adapters';
import { Cover, EmptyState, SectionHead } from '@/components/shiori';
import { useLanguage } from '@/i18n/LanguageProvider';
import { useApp } from '@/state/AppContext';
import { Crown, Star } from 'lucide-react';

export type BestChoice = { kind: 'GENRE' | 'EMOTION'; id: number };
export type BestOption = { id: number; name: string };
export function BestBooks({
  genres,
  emotions,
  selection,
  onSelect,
  books,
  loading = false,
  error = '',
  retry,
  sample = false,
}: {
  genres: BestOption[];
  emotions: BestOption[];
  selection: BestChoice | null;
  onSelect: (choice: BestChoice) => void;
  books: BestBookResponse[];
  loading?: boolean;
  error?: string;
  retry?: () => void;
  sample?: boolean;
}) {
  const { t } = useLanguage();
  const a = useApp();
  const options = selection?.kind === 'EMOTION' ? emotions : genres;
  const selected = options.find((option) => option.id === selection?.id);
  const shown = books.slice(0, 10);
  return (
    <section className="home-section best-books-section" aria-label={t('베스트 책')}>
      <SectionHead
        eyebrow="READERS’ BEST BOOKS"
        title={t('독자가 고른 베스트 책')}
        moreLabel="더보기"
        onMore={
          selected
            ? () =>
                a.nav(
                  '/books?' +
                    (selection?.kind === 'GENRE' ? 'genre' : 'mood') +
                    '=' +
                    encodeURIComponent(selected.name),
                )
            : undefined
        }
      />
      <div className="best-books-layout">
        <aside className="best-books-sidebar">
          {(
            [
              { kind: 'EMOTION', title: '감정', options: emotions },
              { kind: 'GENRE', title: '장르', options: genres },
            ] as const
          ).map((group) => (
            <div
              className="best-choice-group"
              role="group"
              aria-label={t(group.title)}
              key={group.kind}
            >
              <h3>{t(group.title)}</h3>
              {group.options.map((option) => (
                <button
                  key={option.id}
                  aria-pressed={selection?.kind === group.kind && selection.id === option.id}
                  onClick={() => onSelect({ kind: group.kind, id: option.id })}
                >
                  {t(option.name)}
                </button>
              ))}
            </div>
          ))}
        </aside>
        <div className="best-books-results" aria-busy={loading}>
          <div className="best-books-caption">
            <h3>{selected ? t(selected.name) + ' ' + t('베스트') : t('베스트 책')}</h3>
            <span>
              {sample ? t('샘플 통계') : t('누적 기준')}
              {!loading && !error && ' · ' + shown.length + t('권')}
            </span>
          </div>
          {loading ? (
            <div className="best-books-loading" role="status">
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
          ) : !shown.length ? (
            <EmptyState
              title={t('이 조건의 베스트 책을 기다리고 있어요')}
              description={t('다른 장르나 감정을 골라보세요.')}
            />
          ) : (
            <ol className="best-books-grid">
              {shown.map((book, index) => (
                <li className="best-book-card" key={book.id}>
                  <button
                    className="best-book-cover"
                    onClick={() => a.nav('/books/' + book.id)}
                    aria-label={book.title}
                  >
                    <Cover book={bookView(book)} />
                  </button>
                  <div className="best-book-rank">
                    <span
                      className={index === 0 ? 'best-rank first' : 'best-rank'}
                      aria-label={t(index + 1 + '위')}
                    >
                      {index === 0 && <Crown size={12} aria-hidden="true" />}
                      {index === 0 ? 'BEST 1' : index + 1}
                    </span>
                  </div>
                  <button
                    className="best-book-title"
                    onClick={() => a.nav('/books/' + book.id)}
                    title={book.title}
                  >
                    <h4>{t(book.title)}</h4>
                  </button>
                  <p className="best-book-author" title={book.author}>
                    {book.author}
                  </p>
                  <p className="best-book-rating">
                    <Star size={12} aria-hidden="true" />
                    <strong>{(book.averageRating ?? 0).toFixed(2)}</strong>
                    <span>/ 10</span>
                  </p>
                  <div className="best-book-counts">
                    <span>
                      {t('평점')} {book.ratingCount}
                    </span>
                    <span>
                      {t('리뷰')} {book.reviewCount}
                    </span>
                    <span>
                      {t('찜')} {book.wishCount}
                    </span>
                  </div>
                </li>
              ))}
            </ol>
          )}
        </div>
      </div>
      <details className="best-books-rules">
        <summary>{t('선정 기준')}</summary>
        <p>
          {t(
            '장르는 리뷰 수, 평균 평점, 찜 수 순으로 비교해요. 감정은 선택한 감정 점수를 먼저 비교해요.',
          )}
        </p>
        <p>
          {t(
            '감정 점수가 0.3 이상인 책만 포함하고, 마지막 동점은 도서 ID 순으로 정해요. 기간 제한 없이 최대 10권을 보여드려요.',
          )}
        </p>
      </details>
    </section>
  );
}
