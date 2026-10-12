import type { ReviewStatus } from './contracts';
export const LIMITS = {
  title: 200,
  images: 10,
  imageBytes: 5 * 1024 * 1024,
  hashtags: 10,
  comment: 1000,
  sentence: 50,
  bio: 100,
  nicknameMin: 2,
  nicknameMax: 20,
  goalMin: 1,
  goalMax: 99,
};
export function validateReview(
  input: {
    title: string;
    content: string;
    bookId: number;
    rating: number;
    emotions: string[];
    tags: string[];
    images: string[];
  },
  status: ReviewStatus,
): string | null {
  if (input.title.length > LIMITS.title) return '제목은 200자까지 입력할 수 있어요.';
  if (input.images.length > LIMITS.images || input.tags.length > LIMITS.hashtags)
    return '이미지와 해시태그는 각각 10개까지 추가할 수 있어요.';
  if (input.rating && (!Number.isInteger(input.rating) || input.rating < 1 || input.rating > 10))
    return '별점은 1–10 정수로 선택해주세요.';
  if (
    status === 'PUBLISHED' &&
    (!input.title.trim() ||
      !input.content.trim() ||
      !input.bookId ||
      !input.rating ||
      !input.emotions.length)
  )
    return '제목, 본문, 도서, 별점, 감정을 모두 입력해주세요.';
  return null;
}
export function validPassword(value: string) {
  return /^(?=.*[A-Za-z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,20}$/.test(value);
}
export function validBirthYear(year: number, now = new Date().getFullYear()) {
  return Number.isInteger(year) && year >= now - 99 && year <= now - 15;
}
export function mergeCursorItems<T extends { id: number }>(current: T[], next: T[]): T[] {
  const merged = new Map(current.map((item) => [item.id, item]));
  next.forEach((item) => merged.set(item.id, item));
  return [...merged.values()];
}
