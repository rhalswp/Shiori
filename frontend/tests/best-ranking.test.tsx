import { afterEach, expect, it, vi } from 'vitest';
import { rankBestBooks, type RankingCandidate } from '@/components/shiori/rankBestBooks';
import { mainApi } from '@/api/services';
import { clearSession } from '@/api/http';
const candidate = (id: number, overrides: Partial<RankingCandidate> = {}): RankingCandidate => ({
  id,
  title: 'Book ' + id,
  author: 'Author',
  thumbnailUrl: null,
  averageRating: 8,
  ratingCount: 1,
  reviewCount: 10,
  wishCount: 0,
  genreIds: [9],
  emotionScores: { 3: 0.5 },
  ...overrides,
});
afterEach(() => {
  vi.restoreAllMocks();
  clearSession();
});
it('compares genre reviews before rating, then wishes, then smaller IDs', () => {
  const items = [
    candidate(6),
    candidate(5, { wishCount: 1 }),
    candidate(4, { averageRating: 9 }),
    candidate(3, { reviewCount: 30, averageRating: 8 }),
    candidate(2, { reviewCount: 20, averageRating: 9 }),
    candidate(7),
    candidate(1, { genreIds: [8], reviewCount: 100 }),
  ];
  expect(rankBestBooks(items, { kind: 'GENRE', id: 9 }).map((book) => book.id)).toEqual([
    3, 2, 4, 5, 6, 7,
  ]);
});
it('filters emotion scores at 0.3 and compares score before all genre tie-breakers', () => {
  const items = [
    candidate(1, { emotionScores: { 3: 0.299 }, reviewCount: 1000 }),
    candidate(2, { emotionScores: { 3: 0.3 } }),
    candidate(3, { emotionScores: { 3: 0.8 }, reviewCount: 1 }),
    candidate(4, { emotionScores: { 3: 0.5 }, reviewCount: 20 }),
    candidate(5, { averageRating: 9 }),
    candidate(6, { wishCount: 1 }),
    candidate(8),
    candidate(7),
  ];
  expect(rankBestBooks(items, { kind: 'EMOTION', id: 3 }).map((book) => book.id)).toEqual([
    3, 4, 5, 6, 7, 8, 2,
  ]);
});
it('returns at most ten without changing input order and allows empty positive-ID results', () => {
  const items = Array.from({ length: 12 }, (_, i) => candidate(12 - i));
  expect(rankBestBooks(items, { kind: 'GENRE', id: 9 }).map((book) => book.id)).toEqual([
    1, 2, 3, 4, 5, 6, 7, 8, 9, 10,
  ]);
  expect(items[0].id).toBe(12);
  expect(rankBestBooks(items, { kind: 'GENRE', id: 999 })).toEqual([]);
});
it('rejects invalid exclusive filters locally and accepts an unknown positive ID', async () => {
  clearSession();
  const fetch = vi
    .spyOn(globalThis, 'fetch')
    .mockResolvedValue(
      new Response(JSON.stringify({ success: true, data: { books: [] } }), { status: 200 }),
    );
  for (const filter of [{}, { genreId: 1, emotionId: 2 }, { genreId: 0 }, { emotionId: -1 }])
    await expect(
      mainApi.bestBooks(filter as Parameters<typeof mainApi.bestBooks>[0]),
    ).rejects.toMatchObject({ status: 400, code: 'INVALID_INPUT' });
  expect(fetch).not.toHaveBeenCalled();
  expect(await mainApi.bestBooks({ genreId: 999 })).toEqual({ books: [] });
  expect(fetch.mock.calls[0][0]).toBe('/api/v1/main/best-books?genreId=999');
});
