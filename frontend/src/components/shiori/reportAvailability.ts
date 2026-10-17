import type { BookReportResponse, BookReportResponse_EmotionAnalysis } from '@/api/contracts';

export const BOOK_REPORT_TABS = [
  ['AI_SUMMARY', 'AI 요약'],
  ['READER_ANALYSIS', '독자 분석'],
  ['EMOTION_ANALYSIS', '감정 분석'],
  ['READER_REACTION', '독자 반응'],
] as const;
export const USER_REPORT_TABS = [
  ['AI_SUMMARY', 'AI 요약'],
  ['READING_PATTERN', '독서 흐름'],
  ['EMOTION_VOLUME', '감정'],
  ['FAVORITE_GENRES', '장르'],
  ['RECENT_KEYWORDS', '키워드'],
] as const;

export function bookEmotionData(analysis: BookReportResponse_EmotionAnalysis | null) {
  const emotions = (analysis?.emotions ?? []).filter(
    (emotion) => Number.isFinite(emotion.score) && emotion.score >= 0 && emotion.score <= 1,
  );
  // An initialized row with no AI source and no human sample is not an observed 0%.
  // Never infer AI provenance from a nonempty row, review count or nonzero score.
  const source: 'ai' | 'mixed' | 'readers' | null =
    !analysis || !emotions.length
      ? null
      : analysis.includesAiScore
        ? analysis.reviewSample > 0
          ? 'mixed'
          : 'ai'
        : analysis.reviewSample > 0
          ? 'readers'
          : null;
  return { source, emotions };
}

export function bookReportAvailability(report: BookReportResponse) {
  const reader = report.readerAnalysis;
  const reaction = report.readerReaction;
  const readers = !!reader && reader.sampleSize >= 5 && reader.ageGroups.length > 0;
  // Zero is a valid score. AI-only scores are available even with no human reviews.
  const emotions = bookEmotionData(report.emotionAnalysis).source !== null;
  const reactions =
    !!reaction &&
    (reaction.reviewCount > 0 ||
      reaction.ratingCount > 0 ||
      reaction.likeCount > 0 ||
      reaction.wishCount > 0 ||
      reaction.topHashtags.length > 0);
  return { readers, emotions, reactions, any: readers || emotions || reactions };
}
