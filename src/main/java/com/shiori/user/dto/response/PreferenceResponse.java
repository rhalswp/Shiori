package com.shiori.user.dto.response;

import com.shiori.emotion.entity.Emotion;
import com.shiori.genre.entity.Genre;

public record PreferenceResponse(
        Long id,
        String name
) {

    public static PreferenceResponse from(Genre genre) {
        return new PreferenceResponse(
                genre.getId(),
                genre.getName()
        );
    }

    public static PreferenceResponse from(Emotion emotion) {
        return new PreferenceResponse(
                emotion.getId(),
                emotion.getName()
        );
    }
}