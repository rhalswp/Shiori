import { mainApi } from '@/api/services';
import { BestBooks, type BestChoice } from '@/components/shiori/BestBooks';
import { useApp } from '@/state/AppContext';
import { useState } from 'react';
import { useRemoteData } from './useRemoteData';

export function ApiBestBooks() {
  const a = useApp();
  const genres = a.backend!.genres.filter((option) => option.id > 0);
  const emotions = a.backend!.emotions.filter((option) => option.id > 0);
  const [choice, setChoice] = useState<BestChoice | null>(null);
  const initial = genres.find((option) => option.name === '문학') ?? genres[0];
  const selection =
    choice ??
    (initial
      ? { kind: 'GENRE' as const, id: initial.id }
      : emotions[0]
        ? { kind: 'EMOTION' as const, id: emotions[0].id }
        : null);
  const key = selection ? selection.kind + ':' + selection.id : '';
  const q = useRemoteData(
    async (signal) => ({
      ...(selection
        ? await mainApi.bestBooks(
            selection.kind === 'GENRE' ? { genreId: selection.id } : { emotionId: selection.id },
            signal,
          )
        : { books: [] }),
      selectionKey: key,
    }),
    [key],
  );
  const current = q.data?.selectionKey === key;
  return (
    <BestBooks
      genres={genres}
      emotions={emotions}
      selection={selection}
      onSelect={setChoice}
      books={current ? (q.data?.books ?? []) : []}
      loading={q.loading || (!!key && !current && !q.error)}
      error={q.error}
      retry={q.retry}
    />
  );
}
