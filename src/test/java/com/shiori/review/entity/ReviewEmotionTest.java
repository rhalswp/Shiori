package com.shiori.review.entity;

import com.shiori.emotion.entity.Emotion;
import com.shiori.user.entity.User;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

class ReviewEmotionTest {

    @Test
    void changesDraftEmotions() {
        User user = mock(User.class);
        Emotion comfort = mock(Emotion.class);
        Emotion empathy = mock(Emotion.class);
        Emotion inspiration = mock(Emotion.class);

        Review draft = Review.draft(user);

        draft.changeDraftEmotions(
                Set.of(comfort, empathy)
        );

        assertEquals(
                Set.of(comfort, empathy),
                draft.getEmotions()
        );

        draft.changeDraftEmotions(
                Set.of(inspiration)
        );

        assertEquals(
                Set.of(inspiration),
                draft.getEmotions()
        );
    }

    @Test
    void clearsDraftEmotions() {
        User user = mock(User.class);
        Emotion emotion = mock(Emotion.class);

        Review draft = Review.draft(user);

        draft.changeDraftEmotions(
                Set.of(emotion)
        );

        draft.changeDraftEmotions(Set.of());

        assertEquals(
                Set.of(),
                draft.getEmotions()
        );
    }
}