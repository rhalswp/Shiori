package com.shiori.sentence.dto.response;

import java.util.List;

public record SentencesResponse(
        List<SentenceResponse> sentences
) {
}