package com.shiori.book.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

/** 국립중앙도서관 ISBN 서지정보 API 응답이다. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NationalLibraryResponse(
        List<NationalLibraryBook> docs
) {
    public List<NationalLibraryBook> safeDocs() {
        return docs == null ? List.of() : docs;
    }
}