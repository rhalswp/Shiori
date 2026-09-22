package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewImage;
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
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewImageRepositoryTest {

    @Autowired
    private ReviewImageRepository imageRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findsOwnedImage() {
        User user = saveUser("owner");

        ReviewImage image = imageRepository.save(
                ReviewImage.uploaded(
                        user,
                        "https://s3.example/reviews/owned.jpg"
                )
        );

        entityManager.flush();
        entityManager.clear();

        ReviewImage found = imageRepository
                .findByIdAndUserIdAndReviewIsNull(
                        image.getId(),
                        user.getId()
                )
                .orElseThrow();

        assertEquals(image.getId(), found.getId());
    }

    @Test
    void rejectsOtherOwner() {
        User owner = saveUser("owner");
        User requester = saveUser("requester");

        ReviewImage image = imageRepository.save(
                ReviewImage.uploaded(
                        owner,
                        "https://s3.example/reviews/private.jpg"
                )
        );

        entityManager.flush();
        entityManager.clear();

        assertTrue(
                imageRepository
                        .findByIdAndUserIdAndReviewIsNull(
                                image.getId(),
                                requester.getId()
                        )
                        .isEmpty()
        );
    }

    @Test
    void ignoresAttachedImage() {
        User user = saveUser("attached");

        Review review = reviewRepository.save(
                Review.draft(user)
        );

        ReviewImage image = ReviewImage.uploaded(
                user,
                "https://s3.example/reviews/attached.jpg"
        );
        image.attachTo(review, 0, true);
        imageRepository.save(image);

        entityManager.flush();
        entityManager.clear();

        assertTrue(
                imageRepository
                        .findByIdAndUserIdAndReviewIsNull(
                                image.getId(),
                                user.getId()
                        )
                        .isEmpty()
        );
    }

    private User saveUser(String prefix) {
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