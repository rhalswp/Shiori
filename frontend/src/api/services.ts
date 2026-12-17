import type * as C from './contracts';
import { apiData, clearSession, request, setSession, ApiError } from './http';

type Query = Record<string, string | number | boolean | readonly number[] | null | undefined>;
export function queryString(input: Query = {}): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(input)) {
    if (value === undefined || value === null || value === '') continue;
    if (Array.isArray(value)) value.forEach((v) => params.append(key, String(v)));
    else params.set(key, String(value));
  }
  return params.size ? '?' + params.toString() : '';
}
const get = <T>(p: string, q?: Query, signal?: AbortSignal) =>
  apiData<T>(p + queryString(q), { signal });
// Public reads must survive session changes during startup.
const publicGet = <T>(path: string) => apiData<T>(path, { auth: 'none' });
const protectedGet = <T>(p: string, q?: Query, signal?: AbortSignal) =>
  apiData<T>(p + queryString(q), { signal, auth: 'required' });
const write = <T>(p: string, method: string, body?: unknown) =>
  apiData<T>(p, { method, body, auth: 'required' });
export type PageQuery = { page?: number; size?: number };
export type ExploreQuery = PageQuery & {
  bookId?: number;
  genreIds?: number[];
  emotionIds?: number[];
  hashtag?: string;
  cursor?: string | null;
  sort?: 'LATEST' | 'POPULAR' | 'VIEW';
};
export type SearchQuery = PageQuery & {
  keyword?: string;
  genreIds?: number[];
  emotionIds?: number[];
  sort?: 'RELEVANCE' | 'LATEST' | 'POPULAR' | 'VIEW';
};
export type WriteReview = Omit<C.ReviewWriteRequest, 'isbn'>;
export const authApi = {
  sendEmail: (email: string) =>
    apiData<C.EmailSendResponse>('/auth/email/send', {
      method: 'POST',
      body: { email },
      auth: 'none',
    }),
  verifyEmail: (email: string, code: string) =>
    apiData<C.EmailVerifyResponse>('/auth/email/verify', {
      method: 'POST',
      body: { email, code },
      auth: 'none',
    }),
  checkNickname: (nickname: string, profile = false) =>
    get<C.NicknameCheckResponse>(profile ? '/users/me/nickname/check' : '/auth/nickname/check', {
      nickname,
    }),
  login: async (body: C.LoginRequest) => {
    const r = await apiData<C.LoginResponse>('/auth/login', { method: 'POST', body, auth: 'none' });
    setSession(r.accessToken, true);
    return r;
  },
  signup: async (body: C.SignupRequest) => {
    const r = await apiData<C.SignupResponse>('/auth/signup', {
      method: 'POST',
      body,
      auth: 'none',
    });
    setSession(r.accessToken, false);
    return r;
  },
  logout: async () => {
    await write<null>('/auth/logout', 'POST');
    clearSession();
  },
};
export const metaApi = {
  genres: () => publicGet<C.GenreListResponse>('/meta/genres'),
  emotions: () => publicGet<C.EmotionListResponse>('/meta/emotions'),
};
export const booksApi = {
  list: (q: SearchQuery = {}, signal?: AbortSignal) =>
    get<C.BookSearchResponse>('/books', q, signal),
  detail: (id: number, signal?: AbortSignal) =>
    get<C.BookDetailResponse>(`/books/${id}`, undefined, signal),
  read: (id: number) => write<C.BookReadResponse>(`/books/${id}/read`, 'POST'),
  wish: (id: number, selected: boolean) =>
    request<void>(`/books/${id}/wish`, { method: selected ? 'POST' : 'DELETE', auth: 'required' }),
  report: (id: number, signal?: AbortSignal) =>
    get<C.BookReportResponse>(`/books/${id}/report`, undefined, signal),
  sentences: (id: number) => get<C.SentencesResponse>(`/books/${id}/sentences`),
};
export const searchApi = {
  suggest: (keyword: string, signal?: AbortSignal) =>
    get<C.SearchSuggestResponse>('/search/suggest', { keyword }, signal),
  search: (
    type: C.IntegratedSearchType,
    q: SearchQuery & { keyword: string },
    signal?: AbortSignal,
  ) => get<C.IntegratedSearchResponse>('/search', { ...q, type }, signal),
  relatedTags: (name: string) => get<C.RelatedHashtagsResponse>('/hashtags/related', { name }),
};
export const reviewsApi = {
  explore: (q: ExploreQuery = {}, signal?: AbortSignal) =>
    get<C.ReviewExploreResponse>('/reviews', q, signal),
  userList: (id: number, q: PageQuery = {}) =>
    get<C.UserReviewListResponse>(`/users/${id}/reviews`, q),
  drafts: (q: PageQuery = {}) => protectedGet<C.DraftListResponse>('/reviews/drafts', q),
  detail: (id: number) => get<C.ReviewDetail>(`/reviews/${id}`),
  save: (body: WriteReview, id?: number) =>
    write<C.ReviewCreateResponse>(id ? `/reviews/${id}` : '/reviews', id ? 'PUT' : 'POST', body),
  remove: (id: number) => write<null>(`/reviews/${id}`, 'DELETE'),
  upload: (files: File[]) => {
    const data = new FormData();
    files.forEach((f) => data.append('files', f));
    return write<C.ImageUploadResponse>('/reviews/images', 'POST', data);
  },
  removeImage: (id: number) => write<null>(`/reviews/images/${id}`, 'DELETE'),
  like: (id: number, selected: boolean) =>
    write<C.ReviewLikeResponse>(`/reviews/${id}/like`, selected ? 'POST' : 'DELETE'),
  bookmark: (id: number, selected: boolean) =>
    write<C.ReviewBookmarkResponse>(`/reviews/${id}/bookmark`, selected ? 'POST' : 'DELETE'),
  commentContext: (id: number, signal?: AbortSignal) =>
    protectedGet<C.CommentContextResponse>(`/comments/${id}/context`, undefined, signal),
  comments: (id: number) => get<C.CommentListResponse>(`/reviews/${id}/comments`),
  createComment: (id: number, body: C.CommentCreateRequest) =>
    write<C.CommentCreateResponse>(`/reviews/${id}/comments`, 'POST', body),
  updateComment: (id: number, content: string) =>
    write<C.CommentUpdateResponse>(`/comments/${id}`, 'PATCH', { content }),
  removeComment: (id: number) => write<null>(`/comments/${id}`, 'DELETE'),
};
export const usersApi = {
  me: () => protectedGet<C.MyProfileResponse>('/users/me'),
  update: (body: C.UpdateMyProfileRequest) =>
    write<C.MyProfileResponse>('/users/me', 'PATCH', body),
  uploadImage: (file: File) => {
    const data = new FormData();
    data.append('file', file);
    return write<C.ProfileImageResponse>('/users/me/profile-image', 'POST', data);
  },
  password: (body: C.UpdatePasswordRequest) => write<null>('/users/me/password', 'PATCH', body),
  remove: async () => {
    await write<null>('/users/me', 'DELETE');
    clearSession();
  },
  profile: (id: number) => get<C.UserProfileResponse>(`/users/${id}`),
  follow: (id: number, selected: boolean) =>
    write<C.FollowResponse>(`/users/${id}/follow`, selected ? 'POST' : 'DELETE'),
  followers: (id: number, q: PageQuery = {}) =>
    get<C.FollowListResponse>(`/users/${id}/followers`, q),
  followings: (id: number, q: PageQuery = {}) =>
    get<C.FollowListResponse>(`/users/${id}/followings`, q),
  goal: () => protectedGet<C.ReadingGoalResponse>('/users/me/goal'),
  library: (type: 'BOOKMARK' | 'WISH' | 'READ', q: PageQuery = {}) =>
    protectedGet<C.LibraryListResponse>('/users/me/library', { ...q, type }),
  report: (id: number, signal?: AbortSignal) =>
    request<C.UserReportResponse>(`/users/${id}/report`, { auth: 'required', signal }),
  sentences: (id: number) => get<C.SentencesResponse>(`/users/${id}/sentences`),
  addSentence: (body: C.SentenceCreateRequest) =>
    write<C.SentenceCreateResponse>('/users/me/sentences', 'POST', body),
  removeSentence: (id: number) => write<null>(`/sentences/${id}`, 'DELETE'),
};
export const mainApi = {
  hero: () => publicGet<C.MainHeroCommonResponse>('/main/hero/common'),
  personal: () => protectedGet<C.MainHeroPersonalResponse | null>('/main/hero/personal'),
  popularReviews: () => publicGet<C.PopularReviewsResponse>('/main/popular-reviews'),
  bestBooks: (
    filter: { genreId: number; emotionId?: never } | { emotionId: number; genreId?: never },
    signal?: AbortSignal,
  ) => {
    const ids = [filter.genreId, filter.emotionId].filter((id) => id !== undefined);
    if (ids.length !== 1 || !Number.isInteger(ids[0]) || ids[0]! <= 0)
      return Promise.reject(
        new ApiError(400, 'INVALID_INPUT', '장르 또는 감정 하나를 선택해주세요.'),
      );
    return get<C.BestBooksResponse>('/main/best-books', filter, signal);
  },
  curation: (type: 'GENRE' | 'EMOTION', targetId: number) =>
    get<C.CuratedReviewsResponse>('/main/curation', { type, targetId }),
  recommended: () => publicGet<C.RecommendedBooksResponse>('/main/recommended-books'),
  sentences: () => publicGet<C.SentencesResponse>('/main/sentences'),
};
export const notificationsApi = {
  list: (q: PageQuery = {}) =>
    protectedGet<C.NotificationListResponse>('/users/me/notifications', q),
  unread: () =>
    protectedGet<C.UnreadNotificationCountResponse>('/users/me/notifications/unread-count'),
  readAll: () => write<null>('/users/me/notifications/read-all', 'PATCH'),
  settings: () => protectedGet<C.NotificationSettingsResponse>('/users/me/notification-settings'),
  updateSettings: (body: C.UpdateNotificationSettingsRequest) =>
    write<C.NotificationSettingsResponse>('/users/me/notification-settings', 'PATCH', body),
};
