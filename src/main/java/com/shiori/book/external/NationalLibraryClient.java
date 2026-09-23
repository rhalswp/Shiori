package com.shiori.book.external;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class NationalLibraryClient {

    private static final int PAGE_SIZE = 10;

    private final RestClient restClient;
    private final NationalLibraryProperties properties;

    public NationalLibraryClient(
            @Qualifier("nationalLibraryRestClient")
            RestClient restClient,
            NationalLibraryProperties properties
    ) {
        this.restClient = restClient;
        this.properties = properties;
    }

    /** 국립중앙도서관에서 제목으로 도서를 검색한다. */
    public List<NationalLibraryBook> searchByTitle(
            String keyword
    ) {
        return search("title", keyword);
    }

    /** 국립중앙도서관에서 ISBN이 일치하는 도서를 검색한다. */
    public List<NationalLibraryBook> searchByIsbn(
            String isbn
    ) {
        return search("isbn", isbn);
    }

    private List<NationalLibraryBook> search(
            String parameter,
            String value
    ) {
        if (properties.apiKey() == null
                || properties.apiKey().isBlank()) {
            throw new IllegalStateException(
                    "국립중앙도서관 API 인증키가 필요합니다."
            );
        }

        NationalLibraryResponse response = restClient
                .get()
                .uri(uriBuilder -> uriBuilder
                        .path("/SearchApi.do")
                        .queryParam(
                                "cert_key",
                                properties.apiKey()
                        )
                        .queryParam(
                                "result_style",
                                "json"
                        )
                        .queryParam("page_no", 1)
                        .queryParam(
                                "page_size",
                                PAGE_SIZE
                        )
                        .queryParam(parameter, value)
                        .build())
                .retrieve()
                .body(NationalLibraryResponse.class);

        return response == null
                ? List.of()
                : response.safeDocs();
    }
}