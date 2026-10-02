package com.shiori.review.entity;

import com.shiori.book.entity.Book;
import com.shiori.emotion.entity.Emotion;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

class ReviewUpdateTest {

    @Test
    void updatesPublishedReview() {
        User user = mock(User.class);
        Book book = mock(Book.class);
        Emotion originalEmotion = mock(Emotion.class);
        Emotion updatedEmotion = mock(Emotion.class);
        Hashtag originalHashtag = mock(Hashtag.class);
        Hashtag updatedHashtag = mock(Hashtag.class);

        Review review = Review.draft(user);

        review.writeDraft(
                book,
                "기존 제목",
                "기존 본문",
                (short) 7,
                Set.of(originalEmotion),
                Set.of(originalHashtag),
                "old.jpg"
        );

        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        review.updatePublished(
                "수정 제목",
                "수정 본문",
                (short) 9,
                Set.of(updatedEmotion),
                Set.of(updatedHashtag)
        );

        review.changePublishedThumbnail(
                "new.jpg"
        );

        assertEquals("수정 제목", review.getTitle());
        assertEquals("수정 본문", review.getContent());
        assertEquals((short) 9, review.getRating());
        assertEquals("new.jpg", review.getThumbnailUrl());
        assertEquals(book, review.getBook());
        assertTrue(
                review.getEmotions()
                        .contains(updatedEmotion)
        );
        assertTrue(
                review.getHashtags()
                        .contains(updatedHashtag)
        );
    }

    @Test
    void rejectsDraftUpdate() {
        Review review = Review.draft(
                mock(User.class)
        );

        assertThrows(
                IllegalStateException.class,
                () -> review.updatePublished(
                        "제목",
                        "본문",
                        (short) 8,
                        Set.of(mock(Emotion.class)),
                        Set.of()
                )
        );
    }

    @Test
    void requiresPublishedFields() {
        Review review = Review.draft(
                mock(User.class)
        );

        review.writeDraft(
                mock(Book.class),
                "기존 제목",
                "기존 본문",
                (short) 7,
                Set.of(mock(Emotion.class)),
                Set.of(),
                null
        );

        review.publish(
                OffsetDateTime.now(ZoneOffset.UTC)
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> review.updatePublished(
                        " ",
                        "수정 본문",
                        (short) 8,
                        Set.of(mock(Emotion.class)),
                        Set.of()
                )
        );
    }
}