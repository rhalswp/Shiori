package com.shiori.review.entity;

import com.shiori.book.entity.Book;
import com.shiori.emotion.entity.Emotion;
import com.shiori.user.entity.User;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Getter
@Entity
@Table(name = "reviews")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Review {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "book_id")
    private Book book;

    @Column(length = 200)
    private String title;

    @Column(columnDefinition = "text")
    private String content;

    private Short rating;

    @Column(name = "thumbnail_url", length = 500)
    private String thumbnailUrl;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ReviewStatus status;

    @Column(name = "like_count", nullable = false)
    private int likeCount;

    @Column(name = "comment_count", nullable = false)
    private int commentCount;

    @Column(name = "bookmark_count", nullable = false)
    private int bookmarkCount;

    @Column(name = "view_count", nullable = false)
    private int viewCount;

    @Column(name = "published_at")
    private OffsetDateTime publishedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "deleted_at")
    private OffsetDateTime deletedAt;

    @Getter(AccessLevel.NONE)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "review_emotions",
            joinColumns = @JoinColumn(name = "review_id"),
            inverseJoinColumns = @JoinColumn(name = "emotion_id")
    )
    private Set<Emotion> emotions = new HashSet<>();

    @Getter(AccessLevel.NONE)
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "review_hashtags",
            joinColumns = @JoinColumn(name = "review_id"),
            inverseJoinColumns = @JoinColumn(name = "hashtag_id")
    )
    private Set<Hashtag> hashtags = new HashSet<>();

    /** 발행 필수 항목이 없어도 작성자의 임시저장 리뷰를 만든다. */
    public static Review draft(User user) {
        Review review = new Review();
        review.user = Objects.requireNonNull(user);
        review.status = ReviewStatus.DRAFT;
        return review;
    }

    /** 임시글의 제목과 본문만 변경하고 다른 작성 항목은 유지한다. */
    public void writeDraftText(String title, String content) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException("발행된 리뷰는 임시글로 수정할 수 없습니다.");
        }
        if (title != null && title.length() > 200) {
            throw new IllegalArgumentException("제목은 200자 이하여야 합니다.");
        }
        this.title = title;
        this.content = content;
    }
    /** 임시글에 기존 도서를 연결하거나 선택을 해제한다. */
    public void changeDraftBook(Book book) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException("발행된 리뷰의 도서는 변경할 수 없습니다.");
        }
        this.book = book;
    }
    /** 임시글에서 선택한 감정 목록을 교체한다. */
    public void changeDraftEmotions(Set<Emotion> emotions) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException(
                    "발행된 리뷰의 감정은 임시글 기능으로 변경할 수 없습니다."
            );
        }

        this.emotions.clear();
        this.emotions.addAll(
                Objects.requireNonNull(
                        emotions,
                        "감정 목록이 필요합니다."
                )
        );
    }

    /** 임시글의 별점을 변경하거나 선택을 해제한다. */
    public void changeDraftRating(Short rating) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException(
                    "발행된 리뷰의 별점은 변경할 수 없습니다."
            );
        }

        if (rating != null && (rating < 1 || rating > 10)) {
            throw new IllegalArgumentException(
                    "별점은 1점 이상 10점 이하여야 합니다."
            );
        }

        this.rating = rating;
    }

    /** 임시글의 해시태그를 전달받은 목록으로 교체한다. */
    public void changeDraftHashtags(Set<Hashtag> hashtags) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException(
                    "발행된 리뷰의 해시태그는 변경할 수 없습니다."
            );
        }

        Set<Hashtag> newHashtags = Objects.requireNonNull(hashtags);

        if (newHashtags.size() > 10) {
            throw new IllegalArgumentException(
                    "해시태그는 최대 10개까지 등록할 수 있습니다."
            );
        }

        this.hashtags.clear();
        this.hashtags.addAll(newHashtags);
    }
    /** 임시글의 미리보기 이미지를 변경한다. */
    public void changeDraftThumbnail(
            String thumbnailUrl
    ) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException(
                    "발행된 리뷰의 대표 이미지는 임시글 기능으로 변경할 수 없습니다."
            );
        }

        this.thumbnailUrl = thumbnailUrl;
    }
    /** 임시저장 상태에서만 리뷰 내용을 변경한다. */
    public void writeDraft(
            Book book,
            String title,
            String content,
            Short rating,
            Set<Emotion> emotions,
            Set<Hashtag> hashtags,
            String thumbnailUrl
    ) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException("Only drafts can be written with this method.");
        }
        // 임시저장에서는 별점을 생략할 수 있지만, 입력했다면 1~10점이어야 한다.
        if (rating != null && (rating < 1 || rating > 10)) {
            throw new IllegalArgumentException("별점은 1점 이상 10점 이하여야 합니다.");
        }
        Objects.requireNonNull(hashtags, "해시태그 목록이 필요합니다.");
        // 임시저장에도 발행과 같은 최대 등록 개수를 적용한다.
        if (hashtags.size() > 10) {
            throw new IllegalArgumentException("해시태그는 최대 10개까지 등록할 수 있습니다.");
        }
        this.book = book;
        this.title = title;
        this.content = content;
        this.rating = rating;
        this.thumbnailUrl = thumbnailUrl;
        this.emotions.clear();
        this.emotions.addAll(Objects.requireNonNull(emotions));
        this.hashtags.clear();
        this.hashtags.addAll(hashtags);
    }

    /** 필수 항목을 확인한 뒤 최초 발행 시각을 기록한다. */
    public void publish(OffsetDateTime at) {
        if (status != ReviewStatus.DRAFT) {
            throw new IllegalStateException("Only a draft can be published.");
        }
        if (title == null || title.isBlank()
                || content == null || content.isBlank()
                || book == null || rating == null
                || rating < 1 || rating > 10 || emotions.isEmpty()) {
            throw new IllegalStateException("Required published review fields are missing.");
        }
        OffsetDateTime publishedAt = Objects.requireNonNull(at);
        this.status = ReviewStatus.PUBLISHED;
        this.publishedAt = publishedAt;
    }

    /** 발행된 리뷰의 작성 내용을 변경한다. */
    public void updatePublished(
            String title,
            String content,
            Short rating,
            Set<Emotion> emotions,
            Set<Hashtag> hashtags
    ) {
        if (status != ReviewStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "발행된 리뷰만 이 메서드로 수정할 수 있습니다."
            );
        }

        if (title == null || title.isBlank()
                || content == null || content.isBlank()
                || rating == null
                || rating < 1 || rating > 10
                || emotions == null || emotions.isEmpty()) {
            throw new IllegalArgumentException(
                    "발행 리뷰의 필수 항목이 누락되었습니다."
            );
        }

        Set<Hashtag> newHashtags =
                Objects.requireNonNull(hashtags);

        if (newHashtags.size() > 10) {
            throw new IllegalArgumentException(
                    "해시태그는 최대 10개까지 등록할 수 있습니다."
            );
        }

        this.title = title;
        this.content = content;
        this.rating = rating;

        this.emotions.clear();
        this.emotions.addAll(emotions);

        this.hashtags.clear();
        this.hashtags.addAll(newHashtags);
    }

    /** 발행된 리뷰의 대표 이미지를 변경한다. */
    public void changePublishedThumbnail(
            String thumbnailUrl
    ) {
        if (status != ReviewStatus.PUBLISHED) {
            throw new IllegalStateException(
                    "발행된 리뷰만 대표 이미지를 변경할 수 있습니다."
            );
        }

        this.thumbnailUrl = thumbnailUrl;
    }

    public Set<Emotion> getEmotions() {
        return Collections.unmodifiableSet(emotions);
    }

    public Set<Hashtag> getHashtags() {
        return Collections.unmodifiableSet(hashtags);
    }

    /** 리뷰를 삭제 상태로 변경한다. */
    public void delete(OffsetDateTime at) {
        if (deletedAt != null) {
            throw new IllegalStateException(
                    "이미 삭제된 리뷰입니다."
            );
        }

        deletedAt = Objects.requireNonNull(at);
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
