package com.shiori.review.repository;

import com.shiori.review.entity.ReviewImage;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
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
        String suffix = suffix();

        User user = saveUser(
                "image-" + suffix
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
                () -> assertEquals(
                        user.getId(),
                        saved.getUser().getId()
                ),
                () -> assertEquals(
                        "https://example.com/review-image.jpg",
                        saved.getImageUrl()
                ),
                () -> assertNull(saved.getReview()),
                () -> assertFalse(saved.isThumbnail()),
                () -> assertEquals(
                        0,
                        saved.getDisplayOrder()
                )
        );
    }

    @Test
    void findsExpiredUnattachedImages() {
        String suffix = suffix();

        User user = saveUser(
                "clean-" + suffix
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
        String suffix = suffix();

        User user = saveUser(
                "delete-" + suffix
        );

        ReviewImage image = imageRepository.saveAndFlush(
                ReviewImage.uploaded(
                        user,
                        "https://example.com/delete.jpg"
                )
        );

        Optional<ReviewImage> found =
                imageRepository.findForDelete(
                        image.getId()
                );

        assertTrue(found.isPresent());
        assertEquals(
                image.getId(),
                found.orElseThrow().getId()
        );
    }

    private User saveUser(String nickname) {
        return userRepository.saveAndFlush(
                User.createLocal(
                        nickname + "@example.com",
                        "encoded-password",
                        nickname,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );
    }

    private String suffix() {
        return UUID.randomUUID()
                .toString()
                .substring(0, 8);
    }
}