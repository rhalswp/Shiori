package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.review.entity.ReviewStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewBookmarkRepositoryTest {

    @Autowired
    private ReviewBookmarkRepository bookmarkRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private BookRepository bookRepository;

    @Autowired
    private GenreRepository genreRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesBookmarkOnce() {
        User user = createUser("bookmark");
        Review review = reviewRepository.save(
                Review.draft(user)
        );

        entityManager.flush();

        int first = bookmarkRepository.insertIfAbsent(
                user.getId(),
                review.getId()
        );

        int second = bookmarkRepository.insertIfAbsent(
                user.getId(),
                review.getId()
        );

        entityManager.flush();
        entityManager.clear();

        assertEquals(1, first);
        assertEquals(0, second);
        assertTrue(
                bookmarkRepository.existsByUserIdAndReviewId(
                        user.getId(),
                        review.getId()
                )
        );
        assertEquals(1L, bookmarkRepository.count());
    }

    @Test
    void deletesBookmarkOnce() {
        User user = createUser("delete");
        Review review = reviewRepository.save(
                Review.draft(user)
        );

        entityManager.flush();

        bookmarkRepository.insertIfAbsent(
                user.getId(),
                review.getId()
        );

        int first = bookmarkRepository.deleteByUserIdAndReviewId(
                user.getId(),
                review.getId()
        );

        int second = bookmarkRepository.deleteByUserIdAndReviewId(
                user.getId(),
                review.getId()
        );

        entityManager.flush();
        entityManager.clear();

        assertEquals(1, first);
        assertEquals(0, second);
        assertFalse(
                bookmarkRepository.existsByUserIdAndReviewId(
                        user.getId(),
                        review.getId()
                )
        );
    }

    @Test
    void findsPublishedLibraryBookmarks() {
        User reader = createUser("lib-reader");
        User author = createUser("lib-author");

        Genre genre = genreRepository.findAll()
                .stream()
                .findFirst()
                .orElseThrow();

        Book book = bookRepository.save(
                Book.create(
                        UUID.randomUUID()
                                .toString()
                                .substring(0, 13),
                        "저장한 리뷰의 책",
                        "저자",
                        "출판사",
                        "https://example.com/book.webp",
                        null,
                        null,
                        genre
                )
        );

        Review published = Review.draft(author);
        published.changeDraftBook(book);
        published.writeDraftText(
                "공개 리뷰",
                "공개 리뷰 본문"
        );
        published.changeDraftRating((short) 8);

        Review draft = Review.draft(author);
        draft.changeDraftBook(book);
        draft.writeDraftText(
                "임시저장 리뷰",
                "임시저장 본문"
        );

        Review deleted = Review.draft(author);
        deleted.changeDraftBook(book);
        deleted.writeDraftText(
                "삭제된 리뷰",
                "삭제된 리뷰 본문"
        );
        deleted.changeDraftRating((short) 8);

        reviewRepository.save(published);
        reviewRepository.save(draft);
        reviewRepository.save(deleted);

        entityManager.flush();

        OffsetDateTime publishedAt =
                OffsetDateTime.of(
                        2026, 9, 1,
                        12, 0, 0, 0,
                        ZoneOffset.UTC
                );

        entityManager.createNativeQuery("""
                update reviews
                set status = 'PUBLISHED',
                    published_at = ?1
                where id = ?2
                """)
                .setParameter(1, publishedAt)
                .setParameter(2, published.getId())
                .executeUpdate();

        entityManager.createNativeQuery("""
                update reviews
                set status = 'PUBLISHED',
                    published_at = ?1,
                    deleted_at = ?2
                where id = ?3
                """)
                .setParameter(1, publishedAt)
                .setParameter(2, publishedAt.plusDays(1))
                .setParameter(3, deleted.getId())
                .executeUpdate();

        bookmarkRepository.insertIfAbsent(
                reader.getId(),
                published.getId()
        );

        bookmarkRepository.insertIfAbsent(
                reader.getId(),
                draft.getId()
        );

        bookmarkRepository.insertIfAbsent(
                reader.getId(),
                deleted.getId()
        );

        entityManager.flush();
        entityManager.clear();

        Page<com.shiori.review.entity.ReviewBookmark> result =
                bookmarkRepository.findLibraryBookmarks(
                        reader.getId(),
                        ReviewStatus.PUBLISHED,
                        PageRequest.of(0, 10)
                );

        assertEquals(1L, result.getTotalElements());
        assertEquals(
                published.getId(),
                result.getContent()
                        .getFirst()
                        .getReview()
                        .getId()
        );
        assertEquals(
                "저장한 리뷰의 책",
                result.getContent()
                        .getFirst()
                        .getReview()
                        .getBook()
                        .getTitle()
        );
    }

    private User createUser(String prefix) {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.save(
                User.createLocal(
                        prefix + "-" + suffix + "@example.com",
                        "encoded-password",
                        prefix + "-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }
}