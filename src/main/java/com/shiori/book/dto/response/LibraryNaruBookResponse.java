package com.shiori.book.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LibraryNaruBookResponse(
        @JsonProperty("isbn13")
        String isbn,

        @JsonProperty("bookname")
        String title,

        @JsonProperty("authors")
        String author,

        String publisher,

        @JsonProperty("publication_date")
        String publishedDate,

        @JsonProperty("class_no")
        String classification,

        @JsonProperty("description")
        String contents,

        @JsonProperty("bookImageURL")
        String thumbnailUrl
) {
}
