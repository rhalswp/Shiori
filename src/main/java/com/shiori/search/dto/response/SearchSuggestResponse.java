package com.shiori.search.dto.response;

import java.util.List;

public record SearchSuggestResponse(
        List<BookSuggestionResponse> books,
        List<ReviewSuggestionResponse> reviews,
        List<UserSuggestionResponse> users,
        List<HashtagSuggestionResponse> hashtags
) {
}