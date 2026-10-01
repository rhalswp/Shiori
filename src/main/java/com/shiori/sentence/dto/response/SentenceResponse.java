package com.shiori.sentence.dto.response;

import com.shiori.sentence.entity.Sentence;

public record SentenceResponse(
        Long id,
        Long bookId,
        String content
) {

    public static SentenceResponse from(Sentence sentence) {
        return new SentenceResponse(
                sentence.getId(),
                sentence.getBook().getId(),
                sentence.getContent()
        );
    }
}