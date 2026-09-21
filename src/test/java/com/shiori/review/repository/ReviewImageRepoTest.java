package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewImageRepoTest {

    private final UserRepository userRepository;
    private final ReviewImageRepository imageRepository;

    @Autowired
    ReviewImageRepoTest(
            UserRepository userRepository,
            ReviewImageRepository imageRepository
    ) {
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
    }

    @Test
    void findsUnattachedImageOwnedByUser() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        User user = userRepository.saveAndFlush(
                User.createLocal(
                        "image-repo-" + suffix + "@example.com",
                        "encoded-password",
                        "image-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        ReviewImage image = imageRepository.saveAndFlush(
                ReviewImage.uploaded(
                        user,
                        "https://example.com/review-image.jpg"
                )
        );

        Optional<ReviewImage> found =
                imageRepository.findByIdAndUserIdAndReviewIsNull(
                        image.getId(),
                        user.getId()
                );

        assertTrue(found.isPresent());

        ReviewImage saved = found.orElseThrow();

        assertAll(
                () -> assertNotNull(saved.getId()),
                () -> assertEquals(user.getId(), saved.getUser().getId()),
                () -> assertEquals(
                        "https://example.com/review-image.jpg",
                        saved.getImageUrl()
                ),
                () -> assertNull(saved.getReview()),
                () -> assertFalse(saved.isThumbnail()),
                () -> assertEquals(0, saved.getDisplayOrder())
        );
    }
}
