import { afterEach, expect, it, vi } from 'vitest';
import { createBookCoverLookup } from '@/api/bookCoverLookup';

afterEach(() => vi.useRealTimers());
it('matches the book ID rather than a similar title and shares/cache reuses catalog searches', async () => {
  const search = vi.fn().mockResolvedValue([
    { id: 2, thumbnailUrl: 'wrong-edition.jpg' },
    { id: 1, thumbnailUrl: 'actual-cover.jpg' },
  ]);
  const lookup = createBookCoverLookup(search);
  expect(
    await Promise.all([
      lookup({ id: 1, title: '같은 제목' }),
      lookup({ id: 1, title: '같은 제목' }),
    ]),
  ).toEqual(['actual-cover.jpg', 'actual-cover.jpg']);
  expect(await lookup({ id: 1, title: '같은 제목' })).toBe('actual-cover.jpg');
  expect(search).toHaveBeenCalledTimes(1);
  expect(await lookup({ id: 3, title: '같은 제목' })).toBeNull();
});
it('bounds long queries and retries errors/misses without permanently caching absent covers', async () => {
  vi.useFakeTimers();
  const search = vi
    .fn()
    .mockRejectedValueOnce(new Error('temporary'))
    .mockResolvedValueOnce([])
    .mockResolvedValue([{ id: 1, thumbnailUrl: 'indexed-later.jpg' }]);
  const lookup = createBookCoverLookup(search),
    book = { id: 1, title: '긴제목'.repeat(30) };
  await expect(lookup(book)).rejects.toThrow('temporary');
  expect(await lookup(book)).toBeNull();
  vi.advanceTimersByTime(30_001);
  expect(await lookup(book)).toBe('indexed-later.jpg');
  expect(search.mock.calls.every(([keyword]) => keyword.length <= 50)).toBe(true);
});
