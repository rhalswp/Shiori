package com.shiori.user.dto.response;

import java.util.List;

public record FollowListResponse(
        List<FollowUserResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}