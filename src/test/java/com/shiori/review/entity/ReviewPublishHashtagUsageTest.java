package com.shiori.review.entity;

import com.shiori.book.entity.Book;
import com.shiori.emotion.entity.Emotion;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

class ReviewPublishHashtagUsageTest {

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
    void leavesHashtagUsageUnchangedWhenPublishFails() {
        Hashtag tag = Hashtag.create("독서");
        Review review = newDraft(tag, null);

        assertThrows(IllegalStateException.class, () -> review.publish(OffsetDateTime.now()));

        assertEquals(ReviewStatus.DRAFT, review.getStatus());
        assertEquals(0, tag.getUsageCount());
    }

    /** 도서와 감정은 발행 조건만 만족시키고 태그 횟수 변화만 검증한다. */
    private Review newDraft(Hashtag tag, String content) {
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
                mock(Book.class),
                "리뷰 제목",
                content,
                (short) 8,
                Set.of(mock(Emotion.class)),
                Set.of(tag),
                null
        );
        return review;
    }
}
