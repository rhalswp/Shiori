package com.shiori.sentence.dto.response;

import com.shiori.sentence.repository.SentenceSummary;

public record SentenceResponse(
        Long id,
        String content,
        AuthorResponse author,
        BookResponse book
) {

    public static SentenceResponse from(SentenceSummary sentence) {
        return new SentenceResponse(
                sentence.getId(),
                sentence.getContent(),
                new AuthorResponse(
                        sentence.getAuthorId(),
                        sentence.getAuthorNickname()
                ),
                new BookResponse(
                        sentence.getBookId(),
                        sentence.getBookTitle()
                )
        );
    }

    public record AuthorResponse(
            Long id,
            String nickname
    ) {
    }

    public record BookResponse(
            Long id,
            String title
    ) {
    }
}