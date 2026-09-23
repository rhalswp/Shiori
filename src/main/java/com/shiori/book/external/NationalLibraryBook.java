package com.shiori.book.external;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** 국립중앙도서관 ISBN 서지정보 검색 결과 한 건이다. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record NationalLibraryBook(
        @JsonProperty("EA_ISBN")
        String isbn,

        @JsonProperty("TITLE")
        String title,

        @JsonProperty("AUTHOR")
        String author,

        @JsonProperty("PUBLISHER")
        String publisher,

        @JsonProperty("TITLE_URL")
        String thumbnailUrl,

        @JsonProperty("SUBJECT")
        String subject
) {
}