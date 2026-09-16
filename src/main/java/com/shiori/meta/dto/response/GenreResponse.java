package com.shiori.meta.dto.response;

import com.shiori.genre.entity.Genre;

public record GenreResponse(
        Long id,
        String name,
        Integer displayOrder
) {

    public static GenreResponse from(Genre genre) {
        return new GenreResponse(
                genre.getId(),
                genre.getName(),
                genre.getDisplayOrder()
        );
    }
}