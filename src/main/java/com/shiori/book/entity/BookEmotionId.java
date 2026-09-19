package com.shiori.book.entity;

import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class BookEmotionId implements Serializable {

    private Long bookId;
    private Long emotionId;

    protected BookEmotionId() {
    }

    public BookEmotionId(Long bookId, Long emotionId) {
        this.bookId = bookId;
        this.emotionId = emotionId;
    }

    public Long getBookId() {
        return bookId;
    }

    public Long getEmotionId() {
        return emotionId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof BookEmotionId that)) return false;
        return Objects.equals(bookId, that.bookId)
                && Objects.equals(emotionId, that.emotionId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(bookId, emotionId);
    }
}
