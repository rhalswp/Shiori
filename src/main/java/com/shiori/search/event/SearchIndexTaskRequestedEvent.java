package com.shiori.search.event;

import com.shiori.search.entity.SearchDocumentType;

public record SearchIndexTaskRequestedEvent(
        SearchDocumentType documentType,
        Long documentId
) {
}