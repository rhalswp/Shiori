package com.shiori.review.dto.response;

import java.util.List;

public record CommentListResponse(
        List<CommentResponse> content
) {
}