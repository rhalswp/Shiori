package com.shiori.review.entity;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewImageDbTest {

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesUploadedImageAndAttachesItToReview() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User author = User.createLocal("image-" + suffix + "@example.com",
                "encoded-password", "image-" + suffix, (short) 2000, Gender.NONE, 5);
        entityManager.persist(author);

        Review review = Review.draft(author);
        entityManager.persist(review);

        ReviewImage image = ReviewImage.uploaded(author, "https://example.com/review-image.jpg");
        image.attachTo(review, 2, true);
        entityManager.persist(image);

        // 영속성 캐시를 비워 실제 DB에 저장된 연결과 표시 정보를 확인한다.
        entityManager.flush();
        entityManager.clear();
        ReviewImage saved = entityManager.find(ReviewImage.class, image.getId());

        assertEquals(author.getId(), saved.getUser().getId());
        assertEquals(review.getId(), saved.getReview().getId());
        assertEquals("https://example.com/review-image.jpg", saved.getImageUrl());
        assertEquals(2, saved.getDisplayOrder());
        assertTrue(saved.isThumbnail());
        assertNotNull(saved.getCreatedAt());
    }
}
