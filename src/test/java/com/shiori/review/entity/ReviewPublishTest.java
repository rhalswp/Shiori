package com.shiori.review.entity;

import com.shiori.book.entity.Book;
import com.shiori.emotion.entity.Emotion;
import com.shiori.genre.entity.Genre;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ReviewPublishTest {

    @Test
    void increasesHashtagUsageOnlyOnFirstPublish() {
        Hashtag tag = Hashtag.create("독서");
        Review review = newDraft(tag, "본문");
        OffsetDateTime publishedAt = OffsetDateTime.parse("2026-09-18T10:00:00+09:00");

        assertEquals(0, tag.getUsageCount());

        review.publish(publishedAt);

        assertEquals(ReviewStatus.PUBLISHED, review.getStatus());
        assertEquals(1, tag.getUsageCount());
        assertThrows(IllegalStateException.class, () -> review.publish(publishedAt));
        assertEquals(1, tag.getUsageCount());
    }

    @Test
    void updatesBookCountersOnlyOnFirstPublish() {
        Book book = newBook();
        Review review = newDraft(Hashtag.create("독서"), "본문", book);
        OffsetDateTime publishedAt = OffsetDateTime.parse("2026-09-18T10:00:00+09:00");

        review.publish(publishedAt);

        assertEquals(1, book.getReviewCount());
        assertEquals(1, book.getRatingCount());
        assertEquals(8, book.getRatingSum());

        assertThrows(IllegalStateException.class, () -> review.publish(publishedAt));
        assertEquals(1, book.getReviewCount());
        assertEquals(1, book.getRatingCount());
        assertEquals(8, book.getRatingSum());
    }

    @Test
    void leavesCountersUnchangedWhenPublishFails() {
        Hashtag tag = Hashtag.create("독서");
        Book book = newBook();
        Review review = newDraft(tag, null, book);

        assertThrows(IllegalStateException.class, () -> review.publish(OffsetDateTime.now()));

        assertEquals(ReviewStatus.DRAFT, review.getStatus());
        assertEquals(0, tag.getUsageCount());
        assertEquals(0, book.getReviewCount());
        assertEquals(0, book.getRatingCount());
        assertEquals(0, book.getRatingSum());
    }

    private Review newDraft(Hashtag tag, String content) {
        return newDraft(tag, content, newBook());
    }

    /** 감정은 발행 조건만 만족시키고 도서와 태그의 집계 변화를 검증한다. */
    private Review newDraft(Hashtag tag, String content, Book book) {
        User user = User.createLocal(
                "publish-test@example.com",
                "encoded-password",
                "publish-test",
                (short) 2000,
                Gender.NONE,
                5
        );
        Review review = Review.draft(user);
        review.writeDraft(
                book,
                "리뷰 제목",
                content,
                (short) 8,
                Set.of(mock(Emotion.class)),
                Set.of(tag),
                null
        );
        return review;
    }

    private Book newBook() {
        return Book.create(
                "9780000000001",
                "테스트 도서",
                "작가",
                null,
                null,
                null,
                null,
                mock(Genre.class)
        );
    }
}
