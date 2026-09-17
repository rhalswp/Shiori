package com.shiori.review.entity;

import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReviewHashtagLimitTest {

    @Test
    void acceptsTenHashtags() {
        Review review = newDraft();

        writeHashtags(review, tags(10));

        assertEquals(10, review.getHashtags().size());
    }

    @Test
    void rejectsElevenHashtagsWithoutReplacingExistingTags() {
        Review review = newDraft();
        Set<Hashtag> original = tags(1);
        writeHashtags(review, original);

        assertThrows(IllegalArgumentException.class, () -> writeHashtags(review, tags(11)));

        assertEquals(original, review.getHashtags());
    }

    private Review newDraft() {
        User user = User.createLocal(
                "hashtags@example.com",
                "encoded-password",
                "hashtag-user",
                (short) 2000,
                Gender.NONE,
                5
        );
        return Review.draft(user);
    }

    private void writeHashtags(Review review, Set<Hashtag> hashtags) {
        review.writeDraft(null, "임시 제목", "임시 내용", null, Set.of(), hashtags, null);
    }

    private Set<Hashtag> tags(int count) {
        Set<Hashtag> hashtags = new HashSet<>();
        for (int index = 0; index < count; index++) {
            hashtags.add(Hashtag.create("태그" + index));
        }
        return hashtags;
    }
}
