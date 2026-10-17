import { lookupBookCover } from '@/api/bookCoverLookup';
import type { BookSource } from '@/api/adapters';
import { bookView } from '@/api/adapters';
import { mainApi } from '@/api/services';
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
  const q = useRemoteData(async () => {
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
      ...new Map(
        result.reviews.flatMap((r) =>
          r.book && !r.book.thumbnailUrl && !covers.get(r.book.id)?.thumbnailUrl
            ? [[r.book.id, r.book] as const]
            : [],
        ),
      ).values(),
    ];
    await Promise.allSettled(
      missing.map(async (book) => {
        const thumbnailUrl = await lookupBookCover(book);
        if (thumbnailUrl) covers.set(book.id, { ...book, thumbnailUrl });
      }),
    );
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
            thumbnailUrl: r.book.thumbnailUrl?.trim() || covers.get(r.book.id)?.thumbnailUrl || null,
          })
        : null,
    }));
  }, [kind, id]);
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
