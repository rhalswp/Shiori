package com.shiori.book.client;

import com.shiori.book.config.LibraryNaruProperties;
import com.shiori.book.dto.response.LibraryNaruBookResponse;
import com.shiori.book.dto.response.LibraryNaruResponse;
import com.shiori.book.support.IsbnNormalizer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Optional;

@Component
public class LibraryNaruClient {

    private final RestClient restClient;

    private final LibraryNaruProperties properties;

    public LibraryNaruClient(
            @Qualifier("libraryNaruRestClient") RestClient restClient,
            LibraryNaruProperties properties
    ) {
        this.restClient = restClient;
        this.properties = properties;
    }

    public Optional<LibraryNaruBookResponse> findByIsbn(String isbn) {
        String normalizedIsbn = IsbnNormalizer.normalize(isbn);
        String apiKey = properties.apiKey();

        if (apiKey == null || apiKey.isBlank()) {
            throw new LibraryNaruException(
                    "도서관 정보나루 API 인증키가 설정되지 않았습니다."
            );
        }

        LibraryNaruResponse result;

        try {
            result = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/api/srchDtlList")
                            .queryParam("authKey", apiKey)
                            .queryParam("isbn13", normalizedIsbn)
                            .queryParam("format", "json")
                            .queryParam("loaninfoYN", "N")
                            .build())
                    .retrieve()
                    .body(LibraryNaruResponse.class);
        } catch (RestClientException exception) {
            throw new LibraryNaruException(
                    "도서관 정보나루 API 호출에 실패했습니다."
            );
        }

        if (result == null || result.response() == null) {
            throw new LibraryNaruException(
                    "도서관 정보나루 API 응답이 올바르지 않습니다."
            );
        }

        LibraryNaruResponse.Response response = result.response();

        if ((response.error() != null && !response.error().isBlank())
                || (response.errCode() != null && !response.errCode().isBlank())) {
            if ("outOflimit".equals(response.errCode())) {
                throw new LibraryNaruException(
                        "도서관 정보나루 API 호출 한도를 초과했습니다. 등록된 서버 IP와 호출량을 확인해 주세요."
                );
            }

            throw new LibraryNaruException(
                    "도서관 정보나루 API가 오류를 반환했습니다."
            );
        }

        if (response.detail() == null) {
            throw new LibraryNaruException(
                    "도서관 정보나루 API 도서 목록이 누락되었습니다."
            );
        }

        return response.detail().stream()
                .filter(detail -> detail != null && detail.book() != null)
                .map(LibraryNaruResponse.Detail::book)
                .filter(book -> matchesIsbn(book.isbn(), normalizedIsbn))
                .findFirst();
    }

    private boolean matchesIsbn(String sourceIsbn, String requestedIsbn) {
        try {
            return requestedIsbn.equals(
                    IsbnNormalizer.normalize(sourceIsbn)
            );
        } catch (IllegalArgumentException exception) {
            return false;
        }
    }
}
