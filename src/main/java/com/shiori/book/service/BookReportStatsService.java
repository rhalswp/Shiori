package com.shiori.book.service;

import com.shiori.book.dto.response.BookReportResponse;
import com.shiori.book.dto.response.BookReportResponse.*;
import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.repository.BookReportRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookReportStatsService {

    private static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Seoul");
    private static final int MIN_READERS = 5;

    private final BookRepository bookRepository;
    private final BookReportRepository reportRepository;

    // 여러 집계 쿼리가 하나의 DB 스냅샷을 사용하도록 조회 트랜잭션 고정
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public BookReportResponse findReport(Long bookId) {
        Book book = bookRepository.findById(bookId)
                .orElseThrow(() -> new BusinessException(ErrorCode.BOOK_NOT_FOUND));
        OffsetDateTime now = OffsetDateTime.now(SERVICE_ZONE).truncatedTo(ChronoUnit.MICROS);
        ReaderAnalysis readers = createReaderAnalysis(bookId, now.getYear());
        EmotionAnalysis emotions = createEmotionAnalysis(bookId);
        ReaderReaction reactions = createReaderReaction(bookId, book.getWishCount());
        return BookReportResponse.create(
                bookId, book.getTitle(), book.getAuthor(),
                readers, emotions, reactions, now
        ).withInsights(createInsights(readers, emotions, reactions));
    }

    private ReaderAnalysis createReaderAnalysis(Long bookId, int year) {
        List<BookReportRepository.ReaderGroup> rows = reportRepository.findReaderGroups(
                bookId, ShelfStatus.READ, UserRole.AI
        );
        long sample = rows.stream().mapToLong(BookReportRepository.ReaderGroup::getReaderCount).sum();
        if (sample < MIN_READERS) {
            return new ReaderAnalysis(sample, List.of(), List.of(), List.of(), List.of());
        }

        Map<Integer, Long> ages = new TreeMap<>();
        Map<Gender, Long> genders = new EnumMap<>(Gender.class);
        Map<Integer, Map<Gender, Long>> combined = new TreeMap<>();
        for (BookReportRepository.ReaderGroup row : rows) {
            int ageBand = Math.min(80, Math.max(0, year - row.getBirthYear()) / 10 * 10);
            ages.merge(ageBand, row.getReaderCount(), Long::sum);
            genders.merge(row.getGender(), row.getReaderCount(), Long::sum);
            combined.computeIfAbsent(ageBand, ignored -> new EnumMap<>(Gender.class))
                    .merge(row.getGender(), row.getReaderCount(), Long::sum);
        }
        List<Distribution> ageGroups = ages.entrySet().stream()
                .map(entry -> new Distribution(ageLabel(entry.getKey()), entry.getValue(),
                        ratio(entry.getValue(), sample))).toList();
        List<Distribution> genderGroups = Arrays.stream(Gender.values())
                .map(gender -> new Distribution(gender.name(), genders.getOrDefault(gender, 0L),
                        ratio(genders.getOrDefault(gender, 0L), sample))).toList();
        List<AgeGenderGroup> groups = new ArrayList<>();
        combined.forEach((age, values) -> values.forEach((gender, count) ->
                groups.add(new AgeGenderGroup(ageLabel(age), gender.name(), count, ratio(count, sample)))));
        long maximum = groups.stream().mapToLong(AgeGenderGroup::count).max().orElse(0);
        List<AgeGenderGroup> primary = groups.stream()
                .filter(group -> group.count() == maximum).toList();
        return new ReaderAnalysis(sample, ageGroups, genderGroups, groups, primary);
    }

    private EmotionAnalysis createEmotionAnalysis(Long bookId) {
        List<BookEmotion> rows = reportRepository.findEmotionScores(bookId);
        List<EmotionScore> scores = rows.stream()
                .map(row -> new EmotionScore(row.getEmotion().getId(),
                        row.getEmotion().getName(), row.getMergedScore())).toList();
        int sample = rows.stream().mapToInt(BookEmotion::getReviewSample).max().orElse(0);
        boolean includesAi = rows.stream().anyMatch(row -> row.getAiScore() != null);
        List<EmotionScore> top = scores.stream()
                .filter(score -> score.score().signum() > 0).limit(3).toList();
        return new EmotionAnalysis(sample, includesAi, scores, top);
    }

    private ReaderReaction createReaderReaction(Long bookId, int wishCount) {
        BookReportRepository.ReviewAggregate aggregate = reportRepository.findReviewAggregate(
                bookId, ReviewStatus.PUBLISHED, UserRole.AI
        );
        BigDecimal average = aggregate.getRatingCount() == 0 ? null
                : BigDecimal.valueOf(aggregate.getRatingSum()).divide(
                        BigDecimal.valueOf(aggregate.getRatingCount()), 2, RoundingMode.HALF_UP);
        Map<Integer, Long> counts = new HashMap<>();
        reportRepository.findRatingGroups(bookId, ReviewStatus.PUBLISHED)
                .forEach(row -> counts.put(row.getScore().intValue(), row.getReviewCount()));
        List<RatingBucket> distribution = new ArrayList<>();
        // 평점이 없는 경우를 0점으로 표시하지 않도록 분포도 비워 둠
        if (aggregate.getRatingCount() > 0) {
            for (int score = 1; score <= 10; score++) {
                distribution.add(new RatingBucket(score, counts.getOrDefault(score, 0L)));
            }
        }
        List<TagCount> tags = reportRepository.findTopHashtags(
                bookId, ReviewStatus.PUBLISHED, PageRequest.of(0, 5)
        ).stream().map(row -> new TagCount(row.getId(), row.getName(), row.getReviewCount())).toList();
        return new ReaderReaction(average, aggregate.getRatingCount(), aggregate.getReviewCount(),
                aggregate.getAiReviewCount(), aggregate.getLikeCount(), wishCount, distribution, tags);
    }

    private String ageLabel(int band) {
        return band == 0 ? "10대 미만" : band == 80 ? "80대 이상" : band + "대";
    }

    private Map<Page, String> createInsights(
            ReaderAnalysis readers, EmotionAnalysis emotions, ReaderReaction reactions
    ) {
        Map<Page, String> result = new EnumMap<>(Page.class);
        if (!readers.primaryGroups().isEmpty()) {
            String groups = readers.primaryGroups().stream()
                    .map(group -> group.ageGroup() + " " + genderLabel(group.gender())
                            + " " + group.count() + "명")
                    .collect(Collectors.joining(", "));
            result.put(Page.READER_ANALYSIS, "읽음 등록이 가장 많은 사용자층은 " + groups
                    + (readers.primaryGroups().size() > 1 ? "으로 동률이에요." : "이에요."));
        }
        if (!emotions.emotions().isEmpty()) {
            String names = emotions.topEmotions().stream().map(EmotionScore::name)
                    .collect(Collectors.joining(", "));
            String prefix = emotions.reviewSample() == 0 && emotions.includesAiScore()
                    ? "AI 초기 분석에서 " : "감정 분석에서 ";
            result.put(Page.EMOTION_ANALYSIS, names.isEmpty()
                    ? "감정 자료는 있지만 현재 양의 점수로 나타난 주요 감정은 없어요."
                    : prefix + names + " 점수가 높게 나타났어요. 독자 인원 비율을 뜻하지는 않아요.");
        }
        if (reactions.hasData()) {
            String text = reactions.averageRating() != null
                    ? "등록 평점 " + reactions.ratingCount() + "건의 평균은 "
                    + reactions.averageRating().stripTrailingZeros().toPlainString() + "점이에요."
                    : "현재 " + reactions.wishCount() + "명이 읽고 싶은 책으로 등록했어요.";
            if (reactions.aiReviewCount() > 0) {
                text += " 리뷰 집계에는 AI 작성분 " + reactions.aiReviewCount() + "건이 포함돼요.";
            }
            result.put(Page.READER_REACTION, text);
        }
        return Map.copyOf(result);
    }

    private String genderLabel(String gender) {
        return switch (Gender.valueOf(gender)) {
            case FEMALE -> "여성";
            case MALE -> "남성";
            case NONE -> "성별 미선택";
        };
    }

    private BigDecimal ratio(long count, long total) {
        return BigDecimal.valueOf(count).divide(BigDecimal.valueOf(total), 3, RoundingMode.HALF_UP);
    }
}
