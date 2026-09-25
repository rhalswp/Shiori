package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class ReviewRepositoryTest {

    @Autowired
    private ReviewRepository reviewRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void savesAndFindsDraft() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User author = userRepository.save(User.createLocal("draft-" + suffix + "@example.com",
                "encoded-password", "draft-" + suffix, (short) 2000, Gender.NONE, 5));
        Review draft = reviewRepository.save(Review.draft(author));

        // 영속성 캐시를 비워 저장소가 DB에서 임시글을 다시 읽는지 확인한다.
        entityManager.flush();
        entityManager.clear();
        Review saved = reviewRepository.findById(draft.getId()).orElseThrow();

        assertEquals(ReviewStatus.DRAFT, saved.getStatus());
        assertEquals(author.getId(), saved.getUser().getId());
    }

    @Test
    void findsDeletedReviewForUpdate() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "deleted-" + suffix + "@example.com",
                        "encoded-password",
                        "deleted-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Review review = Review.draft(author);

        review.delete(
                OffsetDateTime.of(
                        2026,
                        9,
                        25,
                        12,
                        0,
                        0,
                        0,
                        ZoneOffset.UTC
                )
        );

        Review saved = reviewRepository.save(review);

        entityManager.flush();
        entityManager.clear();

        Review found = reviewRepository
                .findByIdForUpdate(saved.getId())
                .orElseThrow();

        assertEquals(
                saved.getId(),
                found.getId()
        );

        assertNotNull(
                found.getDeletedAt()
        );
    }
}
