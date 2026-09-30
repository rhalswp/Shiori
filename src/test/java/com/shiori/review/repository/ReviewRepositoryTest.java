package com.shiori.review.repository;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private EmotionRepository emotionRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndFindsDraft() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "draft-" + suffix + "@example.com",
                        "encoded-password",
                        "draft-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Review draft = reviewRepository.save(
                Review.draft(author)
        );

        entityManager.flush();
        entityManager.clear();

        Review saved = reviewRepository
                .findById(draft.getId())
                .orElseThrow();

        assertEquals(
                ReviewStatus.DRAFT,
                saved.getStatus()
        );
        assertEquals(
                author.getId(),
                saved.getUser().getId()
        );
    }

    @Test
    void findsDeletedReviewForUpdate() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "deleted-" + suffix + "@example.com",
                        "encoded-password",
                        "deleted-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Review review = Review.draft(author);

        review.delete(
                OffsetDateTime.of(
                        2026,
                        9,
                        25,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        Review saved =
                reviewRepository.save(review);

        entityManager.flush();
        entityManager.clear();

        Review found = reviewRepository
                .findByIdForUpdate(saved.getId())
                .orElseThrow();

        assertEquals(
                saved.getId(),
                found.getId()
        );

        assertNotNull(found.getDeletedAt());
    }

    @Test
    void findsUserDrafts() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "author-" + suffix + "@example.com",
                        "encoded-password",
                        "author-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        User other = userRepository.save(
                User.createLocal(
                        "other-" + suffix + "@example.com",
                        "encoded-password",
                        "other-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Review first = Review.draft(author);
        first.writeDraftText(
                "첫 번째 임시글",
                null
        );

        Review second = Review.draft(author);
        second.writeDraftText(
                "두 번째 임시글",
                null
        );

        Review otherDraft = Review.draft(other);
        otherDraft.writeDraftText(
                "다른 사용자 임시글",
                null
        );

        reviewRepository.save(first);
        reviewRepository.save(second);
        reviewRepository.save(otherDraft);

        entityManager.flush();
        entityManager.clear();

        PageRequest pageable = PageRequest.of(
                0,
                1,
                Sort.by(
                        Sort.Order.desc("updatedAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<Review> result =
                reviewRepository
                        .findByUser_IdAndStatusAndDeletedAtIsNull(
                                author.getId(),
                                ReviewStatus.DRAFT,
                                pageable
                        );

        assertEquals(
                1,
                result.getContent().size()
        );
        assertEquals(
                second.getId(),
                result.getContent().getFirst().getId()
        );
        assertEquals(
                2L,
                result.getTotalElements()
        );
        assertEquals(
                2,
                result.getTotalPages()
        );
        assertTrue(result.isFirst());
        assertTrue(result.hasNext());
    }

    @Test
    void findsPublishedReviewsByAuthor() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "published-" + suffix + "@example.com",
                        "encoded-password",
                        "published-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        User other = userRepository.save(
                User.createLocal(
                        "other-published-" + suffix + "@example.com",
                        "encoded-password",
                        "other-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Book olderBook = createBook(suffix + "1");
        Book newerBook = createBook(suffix + "2");
        Book deletedBook = createBook(suffix + "3");

        Emotion emotion = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .getFirst();

        Review older = createPublishedReview(
                author,
                olderBook,
                emotion,
                "이전 리뷰",
                OffsetDateTime.of(
                        2026,
                        9,
                        20,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        Review newer = createPublishedReview(
                author,
                newerBook,
                emotion,
                "최신 리뷰",
                OffsetDateTime.of(
                        2026,
                        9,
                        21,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        createPublishedReview(
                other,
                olderBook,
                emotion,
                "다른 사용자 리뷰",
                OffsetDateTime.of(
                        2026,
                        9,
                        22,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        Review draft = Review.draft(author);
        draft.writeDraftText("임시저장 리뷰", "본문");
        reviewRepository.save(draft);

        Review deleted = createPublishedReview(
                author,
                deletedBook,
                emotion,
                "삭제된 리뷰",
                OffsetDateTime.of(
                        2026,
                        9,
                        23,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        deleted.delete(
                OffsetDateTime.of(
                        2026,
                        9,
                        24,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        entityManager.flush();
        entityManager.clear();

        Page<Review> result =
                reviewRepository.findPublishedReviewsByUserId(
                        author.getId(),
                        ReviewStatus.PUBLISHED,
                        PageRequest.of(0, 1)
                );

        assertEquals(1, result.getContent().size());
        assertEquals(
                newer.getId(),
                result.getContent().getFirst().getId()
        );
        assertEquals(2L, result.getTotalElements());
        assertEquals(2, result.getTotalPages());
        assertTrue(result.isFirst());
        assertTrue(result.hasNext());
        assertEquals(
                newerBook.getId(),
                result.getContent().getFirst().getBook().getId()
        );
        assertEquals(
                author.getId(),
                result.getContent().getFirst().getUser().getId()
        );
        assertTrue(older.getId() < newer.getId());
    }
    @Test
    void countsPublishedUserReviews() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "profile-" + suffix + "@example.com",
                        "encoded-password",
                        "profile-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        User other = userRepository.save(
                User.createLocal(
                        "other-" + suffix + "@example.com",
                        "encoded-password",
                        "other-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Emotion emotion = emotionRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow();

        createPublishedReview(
                author,
                createBook(suffix + "1"),
                emotion,
                "공개 리뷰",
                OffsetDateTime.of(
                        2026,
                        9,
                        20,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        Review draft = Review.draft(author);
        draft.writeDraftText(
                "임시저장 리뷰",
                "임시저장 본문"
        );
        reviewRepository.save(draft);

        Review deleted = createPublishedReview(
                author,
                createBook(suffix + "2"),
                emotion,
                "삭제된 리뷰",
                OffsetDateTime.of(
                        2026,
                        9,
                        21,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        deleted.delete(
                OffsetDateTime.of(
                        2026,
                        9,
                        22,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        createPublishedReview(
                other,
                createBook(suffix + "3"),
                emotion,
                "다른 사용자 리뷰",
                OffsetDateTime.of(
                        2026,
                        9,
                        23,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        entityManager.flush();
        entityManager.clear();

        long count =
                reviewRepository
                        .countByUser_IdAndStatusAndDeletedAtIsNull(
                                author.getId(),
                                ReviewStatus.PUBLISHED
                        );

        assertEquals(1L, count);
    }

    private Book createBook(String suffix) {
        return bookRepository.save(
                Book.create(
                        "978" + suffix,
                        "작성자 리뷰 도서",
                        "테스트 작가",
                        "테스트 출판사",
                        null,
                        null,
                        null,
                        genreRepository.findAll().getFirst()
                )
        );
    }

    private Review createPublishedReview(
            User author,
            Book book,
            Emotion emotion,
            String title,
            OffsetDateTime publishedAt
    ) {
        Review review = Review.draft(author);

        review.writeDraft(
                book,
                title,
                "리뷰 본문",
                (short) 8,
                Set.of(emotion),
                Set.of(),
                null
        );

        review.publish(publishedAt);

        return reviewRepository.save(review);
    }
}