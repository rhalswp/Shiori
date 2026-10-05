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
}
