import type { Book,Review } from '@/types/domain';
import type * as C from './contracts';
export type BookSource = {
  id: number;
  title: string;
  author: string;
  thumbnailUrl?: string | null;
  averageRating?: number | null;
  reviewCount?: number;
  viewCount?: number;
  publisher?: string | null;
};
export function bookView(b: BookSource): Book {
  return {
    id: b.id,
    title: b.title,
    author: b.author,
    thumbnailUrl: b.thumbnailUrl,
    genre: '',
    mood: '',
    emotion: '',
    rating: b.averageRating ?? null,
    reviews: b.reviewCount ?? 0,
    views: b.viewCount ?? 0,
    hue: 0,
    description: '',
    publisher: b.publisher ?? '',
    metricsKnown: b.reviewCount !== undefined,
  };
}
export function bookDetailView(b: C.BookDetailResponse): Book {
  return {
    ...bookView(b),
    isRead: b.isRead,
    isWished: b.isWished,
    genre: b.genre.name,
    description: b.bookIntro ?? '',
    mood: b.topEmotions[0]?.name ?? '',
    emotion: b.topEmotions[0]?.name ?? '',
  };
}
export function reviewView(r: C.UserReviewSummaryResponse, userId?: number): Review {
  return {
    id: r.id,
    title: r.title ?? '',
    bookId: r.book?.id ?? 0,
    userId: r.author.id,
    author: r.author.nickname,
    summary: r.summary ?? '',
    content: '',
    rating: r.rating,
    emotions: r.emotions.map((e) => e.name),
    tags: r.hashtags.map((h) => h.name),
    image: r.thumbnailUrl ?? '',
    likes: r.likeCount,
    views: 0,
    date: r.publishedAt ? new Date(r.publishedAt).toLocaleDateString('ko-KR') : '',
    mine: r.author.id === userId,
    book: r.book ? bookView(r.book) : undefined,
  };
}
export function detailReviewView(r: C.ReviewDetail): Review {
  return {
    ...reviewView(
      {
        ...r,
        title: r.title ?? '',
        book: r.book!,
        thumbnailUrl: r.images.find((i) => i.isThumbnail)?.imageUrl ?? r.book?.thumbnailUrl ?? '',
        summary: (r.content ?? '').slice(0, 120),
      },
      r.isMine ? r.author.id : undefined,
    ),
    content: r.content ?? '',
    likes: r.likeCount - (r.isLiked ? 1 : 0),
    images: [...r.images]
      .sort((a, b) => a.displayOrder - b.displayOrder)
      .map((i) => i.imageUrl ?? '')
      .filter(Boolean),
  };
}
export function formatRelativeTime(value: string, locale: 'ko' | 'ja') {
  const difference = (new Date(value).getTime() - Date.now()) / 1000;
  const unit = difference < -86400 ? 'day' : difference < -3600 ? 'hour' : 'minute';
  return new Intl.RelativeTimeFormat(locale, { numeric: 'auto' }).format(
    Math.round(difference / (unit === 'day' ? 86400 : unit === 'hour' ? 3600 : 60)),
    unit,
  );
}
export function selectedIds(names: string[], metadata: { id: number; name: string }[]): number[] {
  return names.map((name) => {
    const item = metadata.find((m) => m.name === name);
    if (!item) throw Error('장르·감정 목록을 다시 불러와주세요.');
    return item.id;
  });
}
