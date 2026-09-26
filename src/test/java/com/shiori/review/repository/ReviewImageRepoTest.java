package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;
import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;

import jakarta.persistence.EntityManager;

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
    private final JdbcTemplate jdbcTemplate;
    private final EntityManager entityManager;

    @Autowired
    ReviewImageRepoTest(
            UserRepository userRepository,
            ReviewImageRepository imageRepository,
            JdbcTemplate jdbcTemplate,
            EntityManager entityManager
    ) {
        this.userRepository = userRepository;
        this.imageRepository = imageRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.entityManager = entityManager;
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
    @Test
    void findsExpiredUnattachedImages() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User user = userRepository.saveAndFlush(
                User.createLocal(
                        "cleanup-" + suffix + "@example.com",
                        "encoded-password",
                        "cleanup-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        ReviewImage expired = imageRepository.saveAndFlush(
                ReviewImage.uploaded(
                        user,
                        "https://example.com/expired.jpg"
                )
        );

        ReviewImage recent = imageRepository.saveAndFlush(
                ReviewImage.uploaded(
                        user,
                        "https://example.com/recent.jpg"
                )
        );

        OffsetDateTime now =
                OffsetDateTime.now(ZoneOffset.UTC);

        jdbcTemplate.update(
                """
                UPDATE review_images
                SET created_at = ?
                WHERE id = ?
                """,
                now.minusHours(25),
                expired.getId()
        );

        entityManager.clear();

        List<ReviewImage> found =
                imageRepository.findExpiredForCleanup(
                        now.minusHours(24)
                );

        assertTrue(
                found.stream().anyMatch(
                        image -> image.getId()
                                .equals(expired.getId())
                )
        );

        assertFalse(
                found.stream().anyMatch(
                        image -> image.getId()
                                .equals(recent.getId())
                )
        );
    }

    @Test
    void findsImageForDelete() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User user = userRepository.saveAndFlush(
                User.createLocal(
                        "delete-" + suffix + "@example.com",
                        "encoded-password",
                        "delete-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        ReviewImage image = imageRepository.saveAndFlush(
                ReviewImage.uploaded(
                        user,
                        "https://example.com/delete.jpg"
                )
        );

        Optional<ReviewImage> found =
                imageRepository.findForDelete(
                        image.getId(),
                        user.getId()
                );

        assertTrue(found.isPresent());
        assertEquals(
                image.getId(),
                found.orElseThrow().getId()
        );
    }
}
