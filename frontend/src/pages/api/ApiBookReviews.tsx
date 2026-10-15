import { bookView } from '@/api/adapters';
import { reviewsApi } from '@/api/services';
import { EmptyState } from '@/components/shiori';
import { BookReviewPage, BOOK_REVIEW_PAGE_SIZE } from '@/components/shiori/BookReviewPage';
import { useLanguage } from '@/i18n/LanguageProvider';
import { useApp } from '@/state/AppContext';
import { useEffect, useState } from 'react';
import { ApiStatus } from './ApiStatus';
import { useRemoteData } from './useRemoteData';

export function ApiBookReviews({ id }: { id: number }) {
  const a = useApp();
  const { t } = useLanguage();
  const [cursors, setCursors] = useState<(string | null)[]>([null]);
  const [page, setPage] = useState(0);
  const cursor = cursors[page];
  const q = useRemoteData(
    (signal) => reviewsApi.explore({ bookId: id, cursor, size: BOOK_REVIEW_PAGE_SIZE }, signal),
    [id, cursor],
  );
  useEffect(() => {
    if (q.data) a.backend?.cacheReviews(q.data.content);
  }, [q.data]);
  const nextCursor = q.data?.nextCursor;
  const hasNext =
    !!q.data?.hasNext && !!nextCursor && !cursors.slice(0, page + 1).includes(nextCursor);
  return (
    <>
      {(q.loading || q.error) && <ApiStatus {...q} />}
      {!!q.data && !q.loading && !q.error && !q.data.content.length && (
        <EmptyState title={t(page === 0 ? '첫 리뷰를 남겨주세요' : '더 이상 리뷰가 없어요')} />
      )}
      {(page > 0 || !!q.data?.content.length) && (
        <BookReviewPage
          reviews={
            q.loading || q.error
              ? []
              : (q.data?.content ?? []).map((r) => ({
                  id: r.id,
                  title: r.title,
                  book: r.book ? bookView({ ...r.book, thumbnailUrl: r.thumbnailUrl }) : null,
                  author: r.author.nickname,
                  userId: r.author.id,
                  rating: r.rating,
                  likes: r.likeCount,
                }))
          }
          page={page + 1}
          hasNext={hasNext}
          loading={q.loading}
          onPrevious={() => setPage((value) => Math.max(0, value - 1))}
          onNext={() => {
            if (!hasNext || !nextCursor) return;
            setCursors((value) => [...value.slice(0, page + 1), nextCursor]);
            setPage((value) => value + 1);
          }}
        />
      )}
    </>
  );
}
