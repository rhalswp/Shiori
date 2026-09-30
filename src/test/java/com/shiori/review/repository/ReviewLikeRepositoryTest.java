package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewLikeId;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewLikeRepositoryTest {

    @Autowired
    private ReviewLikeRepository likeRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private ReviewBookmarkRepository bookmarkRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesLikeOnce() {
        User user = createUser("like");
        Review review = reviewRepository.save(
                Review.draft(user)
        );

        entityManager.flush();

        int first = likeRepository.insertIfAbsent(
                user.getId(),
                review.getId()
        );

        int second = likeRepository.insertIfAbsent(
                user.getId(),
                review.getId()
        );

        entityManager.flush();
        entityManager.clear();

        ReviewLikeId id = new ReviewLikeId(
                user.getId(),
                review.getId()
        );

        assertEquals(1, first);
        assertEquals(0, second);
        assertTrue(likeRepository.existsById(id));
        assertTrue(
                likeRepository.existsByUserIdAndReviewId(
                        user.getId(),
                        review.getId()
                )
        );
    }

    @Test
    void findsLikedReviewIds() {
        User user = createUser("reaction");

        Review likedReview = reviewRepository.save(
                Review.draft(user)
        );

        Review bookmarkedReview = reviewRepository.save(
                Review.draft(user)
        );

        entityManager.flush();

        likeRepository.insertIfAbsent(
                user.getId(),
                likedReview.getId()
        );

        bookmarkRepository.insertIfAbsent(
                user.getId(),
                bookmarkedReview.getId()
        );

        entityManager.flush();
        entityManager.clear();

        List<Long> likedReviewIds =
                likeRepository.findReviewIdsByUserIdAndReviewIdIn(
                        user.getId(),
                        List.of(
                                likedReview.getId(),
                                bookmarkedReview.getId()
                        )
                );

        assertEquals(
                List.of(likedReview.getId()),
                likedReviewIds
        );
    }

    @Test
    void deletesLikeOnce() {
        User user = createUser("remove");
        Review review = reviewRepository.save(
                Review.draft(user)
        );

        entityManager.flush();

        likeRepository.insertIfAbsent(
                user.getId(),
                review.getId()
        );

        int first =
                likeRepository.deleteByUserIdAndReviewId(
                        user.getId(),
                        review.getId()
                );

        int second =
                likeRepository.deleteByUserIdAndReviewId(
                        user.getId(),
                        review.getId()
                );

        entityManager.flush();
        entityManager.clear();

        assertEquals(1, first);
        assertEquals(0, second);
        assertFalse(
                likeRepository.existsByUserIdAndReviewId(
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