package com.shiori.review.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class RelatedHashtagRepositoryTest {

    @Autowired
    private RelatedHashtagRepository repository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void prioritizesCooccurringTagsAndFillsFromSameBook() {
        Long bookId = insertBook();
        Long unrelatedBookId = insertBook();

        Long mainTag = insertTag();
        Long directTag = insertTag();
        Long bookTag = insertTag();
        Long unrelatedTag = insertTag();

        Long mainReview = insertReview(bookId);
        linkTag(mainReview, mainTag);
        linkTag(mainReview, directTag);

        Long otherReview = insertReview(bookId);
        linkTag(otherReview, bookTag);

        Long anotherReview = insertReview(bookId);
        linkTag(anotherReview, bookTag);

        Long unrelatedReview = insertReview(unrelatedBookId);
        linkTag(unrelatedReview, unrelatedTag);

        List<Long> result = repository.findRelated(mainTag)
                .stream()
                .map(RelatedHashtagRepository.RelatedTag::getId)
                .toList();

        assertThat(result).containsExactly(directTag, bookTag);
    }

    @Test
    void returnsEachTagOnlyOnce() {
        Long bookId = insertBook();
        Long mainTag = insertTag();
        Long relatedTag = insertTag();

        Long firstReview = insertReview(bookId);
        linkTag(firstReview, mainTag);
        linkTag(firstReview, relatedTag);

        Long secondReview = insertReview(bookId);
        linkTag(secondReview, mainTag);
        linkTag(secondReview, relatedTag);

        assertThat(repository.findRelated(mainTag))
                .extracting(RelatedHashtagRepository.RelatedTag::getId)
                .containsExactly(relatedTag);
    }

    @Test
    void returnsEmptyWhenMainTagHasNoPublishedReviews() {
        Long mainTag = insertTag();

        assertThat(repository.findRelated(mainTag)).isEmpty();
    }

    private Long insertBook() {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO books (isbn, title, genre_id)
                VALUES (?, '연관 태그 테스트 도서',
                        (SELECT id FROM genres ORDER BY id LIMIT 1))
                RETURNING id
                """,
                Long.class,
                "rel-" + UUID.randomUUID().toString().substring(0, 12)
        );
    }

    private Long insertTag() {
        return jdbcTemplate.queryForObject(
                """
                INSERT INTO hashtags (name)
                VALUES (?)
                RETURNING id
                """,
                Long.class,
                "연관-" + UUID.randomUUID()
        );
    }

    private Long insertReview(Long bookId) {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        Long userId = jdbcTemplate.queryForObject(
                """
                INSERT INTO users (email, password, nickname, birth_year)
                VALUES (?, 'encoded-password', ?, 2000)
                RETURNING id
                """,
                Long.class,
                "related-" + suffix + "@example.com",
                "related-" + suffix
        );

        return jdbcTemplate.queryForObject(
                """
                INSERT INTO reviews (
                    user_id, book_id, title, content,
                    rating, status, published_at
                )
                VALUES (?, ?, '연관 태그 리뷰', '테스트 본문',
                        8, 'PUBLISHED', now())
                RETURNING id
                """,
                Long.class,
                userId,
                bookId
        );
    }

    private void linkTag(Long reviewId, Long hashtagId) {
        jdbcTemplate.update(
                """
                INSERT INTO review_hashtags (review_id, hashtag_id)
                VALUES (?, ?)
                """,
                reviewId,
                hashtagId
        );
    }

    @Test
    void returnsAtMostNineTagsOrderedByIdWhenCountsTie() {
        Long bookId = insertBook();
        Long mainTag = insertTag();
        Long mainReview = insertReview(bookId);

        linkTag(mainReview, mainTag);

        List<Long> relatedIds = new ArrayList<>();

        for (int index = 0; index < 11; index++) {
            Long tagId = insertTag();
            relatedIds.add(tagId);
            linkTag(mainReview, tagId);
        }

        List<Long> expected = relatedIds.stream()
                .sorted()
                .limit(9)
                .toList();

        assertThat(repository.findRelated(mainTag))
                .extracting(RelatedHashtagRepository.RelatedTag::getId)
                .containsExactlyElementsOf(expected);
    }

    @Test
    void excludesTagsUsedOnlyInInvisibleReviews() {
        Long bookId = insertBook();
        Long mainTag = insertTag();
        Long visibleTag = insertTag();

        Long mainReview = insertReview(bookId);
        linkTag(mainReview, mainTag);
        linkTag(mainReview, visibleTag);

        Long draftReview = insertReview(bookId);
        linkTag(draftReview, insertTag());

        jdbcTemplate.update(
                "UPDATE reviews SET status = 'DRAFT' WHERE id = ?",
                draftReview
        );

        Long deletedReview = insertReview(bookId);
        linkTag(deletedReview, insertTag());

        jdbcTemplate.update(
                "UPDATE reviews SET deleted_at = now() WHERE id = ?",
                deletedReview
        );

        Long deletedAuthorReview = insertReview(bookId);
        linkTag(deletedAuthorReview, insertTag());

        jdbcTemplate.update(
                """
                UPDATE users SET deleted_at = now()
                WHERE id = (SELECT user_id FROM reviews WHERE id = ?)
                """,
                deletedAuthorReview
        );

        assertThat(repository.findRelated(mainTag))
                .extracting(RelatedHashtagRepository.RelatedTag::getId)
                .containsExactly(visibleTag);
    }

    @Test
    void doesNotUseDeletedMainReviewToFindRelatedBooks() {
        Long bookId = insertBook();
        Long mainTag = insertTag();

        Long mainReview = insertReview(bookId);
        linkTag(mainReview, mainTag);

        Long otherReview = insertReview(bookId);
        linkTag(otherReview, insertTag());

        jdbcTemplate.update(
                "UPDATE reviews SET deleted_at = now() WHERE id = ?",
                mainReview
        );

        assertThat(repository.findRelated(mainTag)).isEmpty();
    }
}