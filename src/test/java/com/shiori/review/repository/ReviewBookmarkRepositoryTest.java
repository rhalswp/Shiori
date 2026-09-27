package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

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