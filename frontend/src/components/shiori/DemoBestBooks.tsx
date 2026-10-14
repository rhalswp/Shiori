import { useState } from 'react';
import { useApp, useCatalog } from '@/state/AppContext';
import { BestBooks, type BestChoice } from './BestBooks';
import { rankBestBooks } from './rankBestBooks';

export function DemoBestBooks() {
  const { BOOKS, GENRES, MOODS } = useCatalog();
  const a = useApp();
  const genres = GENRES.map((name, i) => ({ id: i + 1, name }));
  const emotions = MOODS.map((name, i) => ({ id: i + 1, name }));
  const [selection, setSelection] = useState<BestChoice>({ kind: 'GENRE', id: 1 });
  const books = rankBestBooks(
    BOOKS.map((book) => ({
      id: book.id,
      title: book.title,
      author: book.author,
      thumbnailUrl: book.thumbnailUrl ?? null,
      averageRating: book.rating ?? 0,
      ratingCount: book.reviews,
      reviewCount: book.reviews,
      wishCount: a.shelves[book.id] === 'WISH' ? 1 : 0,
      genreIds: genres.filter((genre) => genre.name === book.genre).map((genre) => genre.id),
      emotionScores: Object.fromEntries(
        emotions.map((emotion) => [emotion.id, emotion.name === book.emotion ? 1 : 0]),
      ),
    })),
    selection,
  );
  return (
    <BestBooks
      genres={genres}
      emotions={emotions}
      selection={selection}
      onSelect={setSelection}
      books={books}
      sample
    />
  );
}
