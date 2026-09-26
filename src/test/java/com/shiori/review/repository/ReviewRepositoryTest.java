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
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "draft-" + suffix + "@example.com",
                        "encoded-password",
                        "draft-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Review draft = reviewRepository.save(
                Review.draft(author)
        );

        entityManager.flush();
        entityManager.clear();

        Review saved = reviewRepository
                .findById(draft.getId())
                .orElseThrow();

        assertEquals(
                ReviewStatus.DRAFT,
                saved.getStatus()
        );
        assertEquals(
                author.getId(),
                saved.getUser().getId()
        );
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

        Review saved =
                reviewRepository.save(review);

        entityManager.flush();
        entityManager.clear();

        Review found = reviewRepository
                .findByIdForUpdate(saved.getId())
                .orElseThrow();

        assertEquals(
                saved.getId(),
                found.getId()
        );

        assertNotNull(found.getDeletedAt());
    }

    @Test
    void findsUserDrafts() {
        String suffix = UUID.randomUUID()
                .toString()
                .substring(0, 8);

        User author = userRepository.save(
                User.createLocal(
                        "author-" + suffix + "@example.com",
                        "encoded-password",
                        "author-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        User other = userRepository.save(
                User.createLocal(
                        "other-" + suffix + "@example.com",
                        "encoded-password",
                        "other-" + suffix,
                        (short) 2000,
                        Gender.NONE,
                        5
                )
        );

        Review first = Review.draft(author);
        first.writeDraftText(
                "첫 번째 임시글",
                null
        );

        Review second = Review.draft(author);
        second.writeDraftText(
                "두 번째 임시글",
                null
        );

        Review otherDraft = Review.draft(other);
        otherDraft.writeDraftText(
                "다른 사용자 임시글",
                null
        );

        reviewRepository.save(first);
        reviewRepository.save(second);
        reviewRepository.save(otherDraft);

        entityManager.flush();
        entityManager.clear();

        PageRequest pageable = PageRequest.of(
                0,
                1,
                Sort.by(
                        Sort.Order.desc("updatedAt"),
                        Sort.Order.desc("id")
                )
        );

        Page<Review> result =
                reviewRepository
                        .findByUser_IdAndStatusAndDeletedAtIsNull(
                                author.getId(),
                                ReviewStatus.DRAFT,
                                pageable
                        );

        assertEquals(
                1,
                result.getContent().size()
        );
        assertEquals(
                second.getId(),
                result.getContent().getFirst().getId()
        );
        assertEquals(
                2L,
                result.getTotalElements()
        );
        assertEquals(
                2,
                result.getTotalPages()
        );
        assertTrue(result.isFirst());
        assertTrue(result.hasNext());
    }
}