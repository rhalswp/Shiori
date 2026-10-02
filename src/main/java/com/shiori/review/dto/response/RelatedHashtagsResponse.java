package com.shiori.review.dto.response;

import java.util.List;

public record RelatedHashtagsResponse(
        HashtagResponse mainTag,
        List<HashtagResponse> relatedTags
) {

    public RelatedHashtagsResponse {
        relatedTags = List.copyOf(relatedTags);
    }
}