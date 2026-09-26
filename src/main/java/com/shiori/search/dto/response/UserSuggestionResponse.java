package com.shiori.search.dto.response;

public record UserSuggestionResponse(
        Long id,
        String nickname,
        String profileImageUrl
) {
}