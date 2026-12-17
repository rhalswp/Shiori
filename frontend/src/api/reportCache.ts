type Entry = { value: unknown; expires: number };
const entries = new Map<string, Entry>();
const ttl = 5 * 60_000;
const limit = 50;
let generation = 0;

export function clearReports() {
  generation++;
  entries.clear();
}

// An edit can move a review between books. An unknown previous book requires
// invalidating all book entries; a null book means there was no linked book.
export function invalidateReviewReports(
  authorId: number | undefined,
  bookId: number | null | undefined,
) {
  generation++;
  for (const key of entries.keys()) {
    if (
      key.startsWith('user:')
        ? !authorId || key === 'user:' + authorId
        : bookId === undefined || key === 'book:' + bookId
    )
      entries.delete(key);
  }
}

// A response started before logout or a review change must not refill the cache.
export function reportSlot<T>(kind: 'book' | 'user', id: number) {
  const key = kind + ':' + id;
  const version = generation;
  return {
    read(): T | undefined {
      const entry = entries.get(key);
      if (version !== generation || !entry || entry.expires <= Date.now()) return;
      return entry.value as T;
    },
    store(value: T | undefined) {
      if (version !== generation) return;
      entries.delete(key);
      if (value === undefined) return;
      entries.set(key, { value, expires: Date.now() + ttl });
      if (entries.size > limit) entries.delete(entries.keys().next().value!);
    },
  };
}
