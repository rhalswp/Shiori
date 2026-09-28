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

@SpringBootTest
@Transactional
class ReviewLikeCountRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void updatesLikeCount() {
        Review review = createReview();

        assertEquals(
                1,
                reviewRepository.incrementLikeCount(review.getId())
        );
        assertEquals(
                1,
                reviewRepository.findLikeCount(review.getId())
                        .orElseThrow()
        );

        assertEquals(
                1,
                reviewRepository.decrementLikeCount(review.getId())
        );
        assertEquals(
                0,
                reviewRepository.findLikeCount(review.getId())
                        .orElseThrow()
        );
    }

    @Test
    void doesNotDecreaseBelowZero() {
        Review review = createReview();

        assertEquals(
                0,
                reviewRepository.decrementLikeCount(review.getId())
        );
        assertEquals(
                0,
                reviewRepository.findLikeCount(review.getId())
                        .orElseThrow()
        );
    }

    private Review createReview() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User user = userRepository.save(
                User.createLocal(
                        "like-count-" + suffix + "@example.com",
                        "encoded-password",
                        "like-count-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Review review = reviewRepository.save(
                Review.draft(user)
        );

        entityManager.flush();
        entityManager.clear();

        return review;
    }
}