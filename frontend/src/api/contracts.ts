/** Generated from Drive REST API 2026-10-12 / develop b71abeb. DTOs describe data inside the response envelope. */
export type Gender = 'MALE' | 'FEMALE' | 'NONE';
export type AuthProvider = string;
export type ReviewStatus = 'DRAFT' | 'PUBLISHED';
export type NotificationType = 'LIKE' | 'COMMENT' | 'REPLY' | 'FOLLOW' | 'NEW_REVIEW';
export type NotificationTargetType = 'REVIEW' | 'COMMENT' | 'USER';
export type IntegratedSearchType = 'BOOK' | 'REVIEW' | 'USER';
export type RecommendationStrategy = 'PERSONAL' | 'PREFERENCE' | 'POPULAR';
export type Page =
  | 'AI_SUMMARY'
  | 'READER_ANALYSIS'
  | 'EMOTION_ANALYSIS'
  | 'READER_REACTION'
  | 'DATA_COLLECTING';
export interface EmailSendRequest {
  email: string;
}
export interface EmailVerifyRequest {
  email: string;
  code: string;
}
export interface LoginRequest {
  email: string;
  password: string;
}
export interface NicknameCheckRequest {
  nickname: string;
}
export interface SignupRequest {
  email: string;
  password: string;
  nickname: string;
  birthYear: number;
  gender: Gender;
  genreIds: Array<number>;
  emotionIds: Array<number>;
  monthlyGoal: number;
}
export interface EmailSendResponse {
  expiresIn: number;
}
export interface EmailVerifyResponse {
  verified: boolean;
}
export interface LoginResponse {
  accessToken: string;
  user: LoginResponse_UserInfo;
}
export interface LoginResponse_UserInfo {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
}
export interface NicknameCheckResponse {
  available: boolean;
  message: string;
}
export interface SignupResponse {
  userId: number;
  nickname: string;
  accessToken: string;
}
export interface TokenReissueResponse {
  accessToken: string;
}
export interface BookDetailResponse {
  id: number;
  isbn: string;
  title: string;
  author: string;
  publisher: string | null;
  thumbnailUrl: string | null;
  publishedAt: string | null;
  bookIntro: string | null;
  toc: string | null;
  authorIntro: string | null;
  genre: BookDetailResponse_GenreInfo;
  averageRating: number | null;
  ratingCount: number;
  reviewCount: number;
  viewCount: number;
  isWished: boolean;
  isRead: boolean;
  topEmotions: Array<BookDetailResponse_EmotionInfo>;
  popularHashtags: Array<BookDetailResponse_HashtagInfo>;
}
export interface BookDetailResponse_GenreInfo {
  id: number;
  name: string;
}
export interface BookDetailResponse_EmotionInfo {
  emotionId: number;
  name: string;
  score: number;
}
export interface BookDetailResponse_HashtagInfo {
  id: number;
  name: string;
  count: number;
}
export interface BookReportResponse {
  bookId: number;
  bookTitle: string | null;
  bookAuthor: string;
  pages: Array<Page>;
  aiSummary: string | null;
  readerAnalysis: BookReportResponse_ReaderAnalysis | null;
  emotionAnalysis: BookReportResponse_EmotionAnalysis | null;
  readerReaction: BookReportResponse_ReaderReaction | null;
  insights: Record<Page, string>;
  generatedAt: string;
  expiresAt: string;
}
export interface BookReportResponse_ReaderAnalysis {
  sampleSize: number;
  ageGroups: Array<BookReportResponse_Distribution>;
  genders: Array<BookReportResponse_Distribution>;
  ageGenderGroups: Array<BookReportResponse_AgeGenderGroup>;
  primaryGroups: Array<BookReportResponse_AgeGenderGroup>;
}
export interface BookReportResponse_Distribution {
  label: string;
  count: number;
  ratio: number;
}
export interface BookReportResponse_AgeGenderGroup {
  ageGroup: string;
  gender: string;
  count: number;
  ratio: number;
}
export interface BookReportResponse_EmotionAnalysis {
  reviewSample: number;
  includesAiScore: boolean;
  emotions: Array<BookReportResponse_EmotionScore>;
  topEmotions: Array<BookReportResponse_EmotionScore>;
}
export interface BookReportResponse_EmotionScore {
  id: number;
  name: string;
  score: number;
}
export interface BookReportResponse_ReaderReaction {
  averageRating: number | null;
  ratingCount: number;
  reviewCount: number;
  aiReviewCount: number;
  likeCount: number;
  wishCount: number;
  ratingDistribution: Array<BookReportResponse_RatingBucket>;
  topHashtags: Array<BookReportResponse_TagCount>;
}
export interface BookReportResponse_RatingBucket {
  score: number;
  count: number;
}
export interface BookReportResponse_TagCount {
  id: number;
  name: string;
  count: number;
}
export interface BestBookResponse {
  id: number;
  title: string;
  author: string;
  thumbnailUrl: string | null;
  averageRating: number | null;
  ratingCount: number;
  reviewCount: number;
  wishCount: number;
}
export interface BestBooksResponse {
  books: Array<BestBookResponse>;
}
export interface CuratedReviewResponse {
  id: number;
  title: string;
  thumbnailUrl: string | null;
  rating: number | null;
  book: CuratedReviewResponse_BookSummary | null;
  author: CuratedReviewResponse_AuthorSummary;
  likeCount: number;
  commentCount: number;
  bookmarkCount: number;
  publishedAt: string | null;
}
export interface CuratedReviewResponse_BookSummary {
  id: number;
  title: string;
  author: string;
  thumbnailUrl?: string | null;
}
export interface CuratedReviewResponse_AuthorSummary {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
}
export interface CuratedReviewsResponse {
  reviews: Array<CuratedReviewResponse>;
}
export interface MainHeroCommonResponse {
  recentlyRead: MainHeroCommonResponse_BookSummary | null;
  emotion: MainHeroCommonResponse_ThemedBook | null;
  genre: MainHeroCommonResponse_ThemedBook | null;
}
export interface MainHeroCommonResponse_BookSummary {
  id: number;
  title: string;
  author: string;
  thumbnailUrl: string | null;
}
export interface MainHeroCommonResponse_ThemedBook {
  themeId: number;
  themeName: string;
  book: MainHeroCommonResponse_BookSummary | null;
}
export interface MainHeroPersonalResponse {
  strategy: RecommendationStrategy;
  book: MainHeroPersonalResponse_BookSummary | null;
  reason: string;
}
export interface MainHeroPersonalResponse_BookSummary {
  id: number;
  title: string;
  author: string;
  thumbnailUrl: string | null;
}
export interface PopularReviewResponse {
  id: number;
  title: string;
  thumbnailUrl: string | null;
  rating: number | null;
  book: PopularReviewResponse_BookSummary | null;
  author: PopularReviewResponse_AuthorSummary;
  likeCount: number;
  commentCount: number;
  bookmarkCount: number;
  publishedAt: string | null;
}
export interface PopularReviewResponse_BookSummary {
  id: number;
  title: string;
  author: string;
}
export interface PopularReviewResponse_AuthorSummary {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
}
export interface PopularReviewsResponse {
  reviews: Array<PopularReviewResponse>;
}
export interface RecommendedBookResponse {
  id: number;
  title: string;
  author: string;
  thumbnailUrl: string | null;
}
export interface RecommendedBooksResponse {
  generatedDate: string;
  books: Array<RecommendedBookResponse>;
}
export interface EmotionListResponse {
  emotions: Array<EmotionResponse>;
}
export interface EmotionResponse {
  id: number;
  name: string;
  displayOrder: number;
}
export interface GenreListResponse {
  genres: Array<GenreResponse>;
}
export interface GenreResponse {
  id: number;
  name: string;
  displayOrder: number;
}
export interface UpdateNotificationSettingsRequest {
  likeEnabled?: boolean | null;
  commentEnabled?: boolean | null;
  replyEnabled?: boolean | null;
  followEnabled?: boolean | null;
  newReviewEnabled?: boolean | null;
}
export interface NotificationListResponse {
  notifications: Array<NotificationResponse>;
  page: number;
  size: number;
  hasNext: boolean;
}
export interface NotificationResponse {
  id: number;
  type: NotificationType;
  targetType: NotificationTargetType;
  targetId: number;
  actorNickname: string;
  message: string;
  read: boolean;
  createdAt: string;
}
export interface NotificationSettingsResponse {
  likeEnabled: boolean;
  commentEnabled: boolean;
  replyEnabled: boolean;
  followEnabled: boolean;
  newReviewEnabled: boolean;
}
export interface UnreadNotificationCountResponse {
  unreadCount: number;
}
export interface CommentCreateRequest {
  content: string;
  replyToCommentId?: number | null;
}
export interface CommentUpdateRequest {
  content: string;
}
export interface ReviewExploreRequest {
  bookId?: number | null;
  genreIds?: Array<number> | null;
  emotionIds?: Array<number> | null;
  hashtag?: string | null;
  cursor?: string | null;
  size?: number | null;
  sort?: string | null;
}
export interface ReviewWriteRequest {
  title?: string | null;
  content?: string | null;
  bookId?: number | null;
  isbn?: string | null;
  rating?: number | null;
  emotionIds: Array<number>;
  hashtags: Array<string>;
  imageIds: Array<number>;
  thumbnailImageId?: number | null;
  status: ReviewStatus;
}
export interface CommentCreateResponse {
  id: number;
  parentId: number | null;
  commentCount: number;
}
export interface CommentListResponse {
  content: Array<CommentResponse>;
}
export interface CommentResponse {
  id: number;
  content: string;
  author: CommentResponse_UserInfo;
  replyToUser: CommentResponse_UserInfo | null;
  createdAt: string;
  isMine: boolean;
  isDeleted: boolean;
  replies: Array<CommentResponse>;
}
export interface CommentResponse_UserInfo {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
}
export interface CommentUpdateResponse {
  id: number;
  content: string;
}
export interface DraftListResponse {
  content: Array<DraftSummaryResponse>;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
export interface DraftSummaryResponse {
  id: number;
  title: string;
  bookTitle: string | null;
  updatedAt: string | null;
}
export interface HashtagResponse {
  id: number;
  name: string;
}
export interface ImageUploadResponse {
  images: Array<ImageUploadResponse_ImageItem>;
}
export interface ImageUploadResponse_ImageItem {
  id: number;
  imageUrl: string | null;
}
export interface RelatedHashtagsResponse {
  mainTag: HashtagResponse | null;
  relatedTags: Array<HashtagResponse>;
}
export interface ReviewBookmarkResponse {
  isBookmarked: boolean;
  bookmarkCount: number;
}
export interface ReviewCreateResponse {
  id: number;
  status: ReviewStatus;
}
export interface ReviewDetail {
  id: number;
  title: string | null;
  content: string | null;
  rating: number | null;
  status: ReviewStatus;
  book: ReviewDetail_BookInfo | null;
  author: ReviewDetail_AuthorInfo;
  images: Array<ReviewDetail_ImageInfo>;
  emotions: Array<ReviewDetail_EmotionInfo>;
  hashtags: Array<ReviewDetail_TagInfo>;
  likeCount: number;
  commentCount: number;
  bookmarkCount: number;
  isLiked: boolean;
  isBookmarked: boolean;
  isMine: boolean;
  publishedAt: string | null;
}
export interface ReviewDetail_BookInfo {
  id: number;
  title: string;
  author: string;
  thumbnailUrl: string | null;
}
export interface ReviewDetail_AuthorInfo {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
}
export interface ReviewDetail_ImageInfo {
  id: number;
  imageUrl: string | null;
  isThumbnail: boolean;
  displayOrder: number;
}
export interface ReviewDetail_EmotionInfo {
  id: number;
  name: string;
}
export interface ReviewDetail_TagInfo {
  id: number;
  name: string;
}
export interface ReviewExploreResponse {
  content: Array<UserReviewSummaryResponse>;
  nextCursor: string | null;
  hasNext: boolean;
}
export interface ReviewLikeResponse {
  isLiked: boolean;
  likeCount: number;
}
export interface UserReviewListResponse {
  content: Array<UserReviewSummaryResponse>;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
export interface UserReviewSummaryResponse {
  id: number;
  title: string;
  thumbnailUrl: string | null;
  summary: string;
  rating: number | null;
  book: UserReviewSummaryResponse_BookInfo | null;
  author: UserReviewSummaryResponse_AuthorInfo;
  emotions: Array<UserReviewSummaryResponse_EmotionInfo>;
  hashtags: Array<UserReviewSummaryResponse_HashtagInfo>;
  likeCount: number;
  commentCount: number;
  bookmarkCount: number;
  isLiked: boolean;
  isBookmarked: boolean;
  publishedAt: string | null;
}
export interface UserReviewSummaryResponse_BookInfo {
  id: number;
  title: string;
  author: string;
}
export interface UserReviewSummaryResponse_AuthorInfo {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
}
export interface UserReviewSummaryResponse_EmotionInfo {
  id: number;
  name: string;
}
export interface UserReviewSummaryResponse_HashtagInfo {
  id: number;
  name: string;
}
export interface BookSearchItemResponse {
  id: number;
  isbn: string;
  title: string;
  author: string;
  publisher: string | null;
  thumbnailUrl: string | null;
  averageRating: number | null;
  ratingCount: number;
  reviewCount: number;
  wishCount: number;
  viewCount: number;
}
export interface BookSearchResponse {
  content: Array<BookSearchItemResponse>;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
export interface BookSuggestionResponse {
  id: number;
  title: string;
  author: string;
  publisher: string | null;
  thumbnailUrl: string | null;
  hashtags: Array<string>;
}
export interface HashtagSuggestionResponse {
  id: number;
  name: string;
  usageCount: number;
}
export interface IntegratedReviewSearchItemResponse {
  id: number;
  title: string;
  bookId: number;
  bookTitle: string | null;
  bookAuthor: string;
  bookPublisher: string;
  bookThumbnailUrl: string;
  authorNickname: string;
  content: string;
  thumbnailUrl: string | null;
  hashtags: Array<string>;
  publishedAt: string | null;
  likeCount: number;
  viewCount: number;
}
export interface IntegratedSearchCountResponse {
  book: number | null;
  review: number;
  user: number;
}
export interface IntegratedSearchPageResponse {
  content: Array<unknown>;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
export interface IntegratedSearchResponse {
  keyword: string;
  counts: IntegratedSearchCountResponse;
  related: Array<RelatedSearchItemResponse>;
  result: unknown;
}
export interface IntegratedUserSearchItemResponse {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
  followerCount: number;
  reviewViewCount: number;
}
export interface RelatedSearchItemResponse {
  type: IntegratedSearchType;
  id: number;
  title: string;
}
export interface ReviewSuggestionResponse {
  id: number;
  title: string;
  bookId: number;
  bookTitle: string | null;
  bookAuthor: string;
  bookPublisher: string;
  bookThumbnailUrl: string;
  authorNickname: string;
  content: string;
  thumbnailUrl: string | null;
  hashtags: Array<string>;
}
export interface SearchSuggestResponse {
  books: Array<BookSuggestionResponse>;
  reviews: Array<ReviewSuggestionResponse>;
  users: Array<UserSuggestionResponse>;
}
export interface UserSuggestionResponse {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
}
export interface SentenceResponse {
  id: number;
  content: string;
  author: SentenceResponse_AuthorResponse;
  book: SentenceResponse_BookResponse | null;
}
export interface SentenceResponse_AuthorResponse {
  id: number;
  nickname: string;
}
export interface SentenceResponse_BookResponse {
  id: number;
  title: string;
}
export interface SentencesResponse {
  sentences: Array<SentenceResponse>;
}
export interface UpdateMyProfileRequest {
  nickname?: string | null;
  bio?: string | null;
  monthlyGoal?: number | null;
  genreIds: Array<number>;
  emotionIds: Array<number>;
}
export interface UpdatePasswordRequest {
  currentPassword: string;
  newPassword: string;
}
export interface FollowListResponse {
  content: Array<FollowUserResponse>;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
export interface FollowResponse {
  isFollowing: boolean;
  followerCount: number;
}
export interface FollowUserResponse {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
  isFollowing: boolean;
}
export interface LibraryItemResponse {
  book: LibraryItemResponse_BookInfo | null;
  review: LibraryItemResponse_ReviewInfo | null;
  savedAt: string;
}
export interface LibraryItemResponse_BookInfo {
  id: number;
  title: string;
  author: string;
  thumbnailUrl: string | null;
}
export interface LibraryItemResponse_ReviewInfo {
  id: number;
  title: string;
  thumbnailUrl: string | null;
}
export interface LibraryListResponse {
  content: Array<LibraryItemResponse>;
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}
export interface MyProfileResponse {
  id: number;
  email: string | null;
  nickname: string;
  profileImageUrl: string | null;
  bio: string | null;
  birthYear: number | null;
  gender: Gender;
  monthlyGoal: number;
  provider: AuthProvider;
  genres: Array<PreferenceResponse>;
  emotions: Array<PreferenceResponse>;
  followerCount: number;
  followingCount: number;
}
export interface PreferenceResponse {
  id: number;
  name: string;
}
export interface ProfileImageResponse {
  profileImageUrl: string | null;
}
export interface ReadingGoalResponse {
  monthlyGoal: number;
  readCount: number;
  progress: number;
}
export interface UserProfileResponse {
  id: number;
  nickname: string;
  profileImageUrl: string | null;
  bio: string | null;
  followerCount: number;
  followingCount: number;
  reviewCount: number;
  isFollowing: boolean;
  isMe: boolean;
}
export interface UserReportResponse {
  reviewSample: number;
  readingPattern: UserReportResponse_ReadingPattern;
  emotionVolume: Array<UserReportResponse_CountItem>;
  favoriteGenres: Array<UserReportResponse_GenreItem>;
  recentKeywords: Array<UserReportResponse_CountItem>;
  recentKeywordFrom: string;
  aiComment: string | null;
  generatedAt: string;
  expiresAt: string;
  pages: Array<string>;
}
export interface UserReportResponse_ReadingPattern {
  monthly: Array<UserReportResponse_MonthlyCount>;
}
export interface UserReportResponse_MonthlyCount {
  month: string;
  count: number;
}
export interface UserReportResponse_CountItem {
  id: number;
  name: string;
  count: number;
}
export interface UserReportResponse_GenreItem {
  id: number;
  name: string;
  count: number;
  ratio: number;
}
export interface BookReadResponse {
  isWished: boolean;
  isRead: boolean;
  readAt: string;
}
export interface SentenceCreateRequest {
  content: string;
  bookId: number;
}
export interface SentenceCreateResponse {
  id: number;
}

export interface CommentContextResponse {
  reviewId: number;
  commentId: number;
}
