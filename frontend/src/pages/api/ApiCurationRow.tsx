import type { BookSource } from '@/api/adapters';
import { bookView } from '@/api/adapters';
import { booksApi, mainApi } from '@/api/services';
import { CurationRow } from '@/components/shiori/CurationRow';
import type { PreviewReview } from '@/components/shiori/ReviewPreviewCard';
import { useApp } from '@/state/AppContext';
import { useState } from 'react';
import { useRemoteData } from './useRemoteData';
export function ApiCurationRow({
  kind,
  knownBooks,
}: {
  kind: 'GENRE' | 'EMOTION';
  knownBooks: BookSource[];
}) {
  const a = useApp(),
    metadata = kind === 'GENRE' ? a.backend!.genres : a.backend!.emotions,
    [selected, setSelected] = useState(metadata[0]?.name ?? ''),
    id = metadata.find((m) => m.name === selected)?.id;
  const q = useRemoteData(
    async (signal) => {
      if (!id) return [] as PreviewReview[];
      const result = await mainApi.curation(kind, id);
      const covers = new Map(knownBooks.map((b) => [b.id, b]));
      for (const b of a.catalog?.books ?? [])
        if (b.thumbnailUrl)
          covers.set(b.id, {
            id: b.id,
            title: b.title,
            author: b.author,
            thumbnailUrl: b.thumbnailUrl,
          });
      const missing = [
        ...new Set(
          result.reviews
            .map((r) => r.book?.id)
            .filter((bookId): bookId is number => !!bookId && !covers.get(bookId)?.thumbnailUrl),
        ),
      ];
      const details = await Promise.allSettled(
        missing.map((bookId) => booksApi.detail(bookId, signal)),
      );
      for (const detail of details)
        if (detail.status === 'fulfilled') covers.set(detail.value.id, detail.value);
      return result.reviews.map((r) => ({
        id: r.id,
        title: r.title,
        author: r.author.nickname,
        userId: r.author.id,
        rating: r.rating,
        likes: r.likeCount,
        book: r.book
          ? bookView({
              ...r.book,
              thumbnailUrl: covers.get(r.book.id)?.thumbnailUrl ?? r.thumbnailUrl,
            })
          : null,
      }));
    },
    [kind, id],
  );
  return (
    <CurationRow
      kind={kind === 'GENRE' ? '장르' : '감정'}
      choices={metadata.map((m) => m.name)}
      selected={selected}
      onSelect={setSelected}
      onMore={() =>
        a.nav(
          '/reviews?' + (kind === 'GENRE' ? 'genre' : 'mood') + '=' + encodeURIComponent(selected),
        )
      }
      reviews={q.data ?? []}
      loading={q.loading}
      error={q.error}
      retry={q.retry}
    />
  );
}
