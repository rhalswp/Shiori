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

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@Transactional
class ReviewDetailImageRepositoryTest {

    @Autowired
    private ReviewImageRepository imageRepository;

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findsAttachedImagesInDisplayOrder() {
        User author = createUser();
        Review review = reviewRepository.saveAndFlush(
                Review.draft(author)
        );
        Review other = reviewRepository.saveAndFlush(
                Review.draft(author)
        );

        ReviewImage second = ReviewImage.uploaded(
                author,
                "https://example.com/second.jpg"
        );
        second.attachTo(
                review,
                1,
                false
        );
        imageRepository.save(second);

        ReviewImage first = ReviewImage.uploaded(
                author,
                "https://example.com/first.jpg"
        );
        first.attachTo(
                review,
                0,
                true
        );
        imageRepository.save(first);

        ReviewImage unrelated = ReviewImage.uploaded(
                author,
                "https://example.com/other.jpg"
        );
        unrelated.attachTo(
                other,
                0,
                true
        );
        imageRepository.save(unrelated);

        imageRepository.save(
                ReviewImage.uploaded(
                        author,
                        "https://example.com/unattached.jpg"
                )
        );

        entityManager.flush();
        entityManager.clear();

        List<ReviewImage> images =
                imageRepository
                        .findByReview_IdOrderByDisplayOrderAscIdAsc(
                                review.getId()
                        );

        assertEquals(
                List.of(
                        "https://example.com/first.jpg",
                        "https://example.com/second.jpg"
                ),
                images.stream()
                        .map(ReviewImage::getImageUrl)
                        .toList()
        );
    }

    private User createUser() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        return userRepository.saveAndFlush(
                User.createLocal(
                        "detail-" + suffix + "@example.com",
                        "encoded-password",
                        "detail-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }
}