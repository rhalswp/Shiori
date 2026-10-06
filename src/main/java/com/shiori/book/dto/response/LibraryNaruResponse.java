package com.shiori.book.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record LibraryNaruResponse(
        Response response
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Response(
            List<Detail> detail,
            String error,
            String errCode
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Detail(
            LibraryNaruBookResponse book
    ) {
    }
}
