package com.shiori.book.entity;

import com.shiori.genre.entity.Genre;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;

@Getter
@Entity
@Table(name = "books")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Book {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 20)
    private String isbn;

    @Column(nullable = false, length = 500)
    private String title;

    @Column(length = 300)
    private String author;

    @Column(length = 200)
    private String publisher;

    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    @Column(columnDefinition = "text")
    private String contents;

    @Column(name = "published_at")
    private LocalDate publishedAt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "genre_id", nullable = false)
    private Genre genre;

    @Column(name = "review_count", nullable = false)
    private int reviewCount;

    @Column(name = "rating_sum", nullable = false)
    private int ratingSum;

    @Column(name = "rating_count", nullable = false)
    private int ratingCount;

    @Column(name = "view_count", nullable = false)
    private int viewCount;

    @Enumerated(EnumType.STRING)
    @Column(name = "ai_analysis_status", nullable = false, length = 12)
    private BookAnalysisStatus aiAnalysisStatus;

    @Column(name = "ai_retry_count", nullable = false)
    private short aiRetryCount;

    @Column(name = "ai_fail_reason", length = 200)
    private String aiFailReason;

    @Column(name = "wish_count", nullable = false)
    private int wishCount;

    @Column(name = "read_count", nullable = false)
    private int readCount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(columnDefinition = "text")
    private String toc;

    @Column(name = "author_intro", columnDefinition = "text")
    private String authorIntro;

    /** 외부 도서 정보를 저장할 때 AI 분석을 대기 상태로 시작한다. */
    public static Book create(
            String isbn,
            String title,
            String author,
            String publisher,
            String thumbnailUrl,
            String contents,
            LocalDate publishedAt,
            Genre genre
    ) {
        Book book = new Book();
        book.isbn = Objects.requireNonNull(isbn);
        book.title = Objects.requireNonNull(title);
        book.author = author;
        book.publisher = publisher;
        book.thumbnailUrl = thumbnailUrl;
        book.contents = contents;
        book.publishedAt = publishedAt;
        book.genre = Objects.requireNonNull(genre);
        book.aiAnalysisStatus = BookAnalysisStatus.PENDING;
        return book;
    }

    public static Book create(
            String isbn,
            String title,
            String author,
            String publisher,
            String thumbnailUrl,
            String contents,
            LocalDate publishedAt,
            Genre genre,
            String toc
    ) {
        Book book = create(
                isbn,
                title,
                author,
                publisher,
                thumbnailUrl,
                contents,
                publishedAt,
                genre
        );

        book.toc = toc;

        return book;
    }

    @PrePersist
    private void prePersist() {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    private void preUpdate() {
        this.updatedAt = OffsetDateTime.now(ZoneOffset.UTC);
    }

    public void startAiAnalysis() {
        if (aiAnalysisStatus != BookAnalysisStatus.PENDING
                && aiAnalysisStatus != BookAnalysisStatus.FAILED) {
            throw new IllegalStateException(
                    "대기 또는 실패 상태의 도서만 AI 처리를 시작할 수 있습니다."
            );
        }

        aiAnalysisStatus = BookAnalysisStatus.PROCESSING;
        aiFailReason = null;
    }

    public void recordAiRetry() {
        requireAiProcessing();

        if (aiRetryCount == Short.MAX_VALUE) {
            throw new IllegalStateException(
                    "AI 재시도 횟수의 저장 한도를 초과했습니다."
            );
        }

        aiRetryCount++;
    }

    public void completeAiAnalysis() {
        requireAiProcessing();

        aiAnalysisStatus = BookAnalysisStatus.COMPLETED;
        aiFailReason = null;
    }

    public void failAiAnalysis(String reason) {
        requireAiProcessing();

        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException(
                    "AI 처리 실패 사유가 필요합니다."
            );
        }

        String normalized = reason.strip();
        int count = normalized.codePointCount(
                0,
                normalized.length()
        );

        aiFailReason = count > 200
                ? normalized.substring(
                0,
                normalized.offsetByCodePoints(0, 200)
        )
                : normalized;

        aiAnalysisStatus = BookAnalysisStatus.FAILED;
    }

    private void requireAiProcessing() {
        if (aiAnalysisStatus != BookAnalysisStatus.PROCESSING) {
            throw new IllegalStateException(
                    "AI 처리 중인 도서만 결과를 반영할 수 있습니다."
            );
        }
    }

    public void deferAiAnalysis(
            BookAnalysisStatus previousStatus,
            String previousFailReason
    ) {
        requireAiProcessing();

        if (previousStatus != BookAnalysisStatus.PENDING
                && previousStatus != BookAnalysisStatus.FAILED) {
            throw new IllegalArgumentException(
                    "AI 처리 보류 시 대기 또는 실패 상태로만 복구할 수 있습니다."
            );
        }

        aiAnalysisStatus = previousStatus;
        aiFailReason = previousStatus == BookAnalysisStatus.FAILED
                ? previousFailReason
                : null;
    }
}
