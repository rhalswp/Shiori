import { booksApi } from './services';

type CoverBook = { id: number; title: string };
type SearchCover = { id: number; thumbnailUrl: string | null };

// Read-only catalog search avoids the view-count side effect of book detail GETs.
// Share in-flight searches across genre/emotion rows; cache misses only briefly.
export function createBookCoverLookup(search: (keyword: string) => Promise<SearchCover[]>) {
  const covers = new Map<number, { url: string; expires: number }>();
  const queries = new Map<string, { promise: Promise<SearchCover[]>; expires: number }>();
  return async (book: CoverBook): Promise<string | null> => {
    const cached = covers.get(book.id);
    if (cached && cached.expires > Date.now()) return cached.url;
    const keyword = book.title.trim().slice(0, 50);
    if (!keyword) return null;
    let query = queries.get(keyword);
    if (!query || query.expires <= Date.now()) {
      const promise = search(keyword);
      query = { promise, expires: Date.now() + 30_000 };
      queries.set(keyword, query);
      promise.catch(() => {
        if (queries.get(keyword)?.promise === promise) queries.delete(keyword);
      });
      if (queries.size > 128) queries.delete(queries.keys().next().value!);
    }
    const rows = await query.promise;
    // Titles/editions may match several results. Never borrow another book's image.
    const url = rows.find((row) => row.id === book.id)?.thumbnailUrl?.trim() || null;
    if (url) {
      covers.set(book.id, { url, expires: Date.now() + 5 * 60_000 });
      if (covers.size > 128) covers.delete(covers.keys().next().value!);
    }
    return url;
  };
}

export const lookupBookCover = createBookCoverLookup(
  async (keyword) =>
    (await booksApi.list({ keyword, page: 0, size: 50, sort: 'RELEVANCE' })).content,
);
