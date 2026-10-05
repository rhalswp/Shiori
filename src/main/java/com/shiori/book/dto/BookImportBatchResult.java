package com.shiori.book.dto;

import java.util.List;

public record BookImportBatchResult(
        List<BookImportItemResult> items
) {

    public BookImportBatchResult {
        items = List.copyOf(items);
    }

    public long count(BookImportStatus status) {
        return items.stream()
                .filter(item -> item.status() == status)
                .count();
    }
}