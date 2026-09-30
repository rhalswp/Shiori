package com.shiori.main.service;

import com.shiori.book.entity.Book;

import java.util.Optional;

public record MainHeroCommonSelection(
        Optional<Book> recentlyRead,
        Optional<ThemedBook> emotion,
        Optional<ThemedBook> genre
) {
    public record ThemedBook(Long themeId, Book book) {
    }
}