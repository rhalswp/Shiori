package com.shiori.search.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.search.dto.response.BookSuggestionResponse;
import com.shiori.search.dto.response.ReviewSuggestionResponse;
import com.shiori.search.dto.response.SearchSuggestResponse;
import com.shiori.search.dto.response.UserSuggestionResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SearchSuggestService {

    private static final int LIMIT = 5;
    private static final int MAX_KEYWORD_LENGTH = 50;

    private static final String KOREAN_INITIALS =
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";

    private final ElasticsearchOperations operations;

    public SearchSuggestService(ElasticsearchOperations operations) {
        this.operations = operations;
    }

    public SearchSuggestResponse suggest(String rawKeyword) {
        String keyword = normalize(rawKeyword);

        if ("#".equals(keyword)) {
            return new SearchSuggestResponse(
                    List.of(),
                    List.of(),
                    List.of()
            );
        }

        if (keyword.startsWith("#")) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of(
                            "keyword",
                            "해시태그 검색어는 해시태그 검색 페이지에서 입력해 주세요."
                    )
            );
        }

        List<BookSearchDocument> bookDocuments =
                exactThenPartial(
                        BookSearchDocument.class,
                        "titleExact",
                        "titleInitials",
                        keyword
                );

        List<ReviewSearchDocument> reviewDocuments =
                exactThenPartial(
                        ReviewSearchDocument.class,
                        "titleExact",
                        "titleInitials",
                        keyword
                );

        List<UserSearchDocument> userDocuments =
                exactThenPartial(
                        UserSearchDocument.class,
                        "nicknameExact",
                        "nicknameInitials",
                        keyword
                );

        List<BookSuggestionResponse> books = bookDocuments.stream()
                .map(book -> new BookSuggestionResponse(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getPublisher(),
                        book.getThumbnailUrl(),
                        safeList(book.getHashtags())
                ))
                .toList();

        List<ReviewSuggestionResponse> reviews =
                reviewDocuments.stream()
                        .map(review -> new ReviewSuggestionResponse(
                                review.getId(),
                                review.getTitle(),
                                review.getBookId(),
                                review.getBookTitle(),
                                review.getBookAuthor(),
                                review.getBookPublisher(),
                                review.getBookThumbnailUrl(),
                                review.getNickname(),
                                review.getContent(),
                                review.getThumbnailUrl(),
                                safeList(review.getHashtags())
                        ))
                        .toList();

        List<UserSuggestionResponse> users =
                userDocuments.stream()
                        .map(user -> new UserSuggestionResponse(
                                user.getId(),
                                user.getNickname(),
                                user.getProfileImageUrl()
                        ))
                        .toList();

        return new SearchSuggestResponse(
                books,
                reviews,
                users
        );
    }

    private <T> List<T> exactThenPartial(
            Class<T> documentType,
            String exactField,
            String initialsField,
            String keyword
    ) {
        List<T> exact = searchDocuments(
                documentType,
                exactField,
                initialsField,
                keyword,
                true
        );

        if (!exact.isEmpty()) {
            return exact;
        }

        return searchDocuments(
                documentType,
                exactField,
                initialsField,
                keyword,
                false
        );
    }

    private <T> List<T> searchDocuments(
            Class<T> documentType,
            String exactField,
            String initialsField,
            String keyword,
            boolean exact
    ) {
        boolean initialsQuery = isInitialConsonantQuery(keyword);

        NativeQuery query = NativeQuery.builder()
                .withQuery(root -> root.bool(bool -> {
                    if (exact) {
                        bool.should(clause -> clause.term(term -> term
                                .field(exactField)
                                .value(keyword)
                        ));

                        if (initialsQuery) {
                            bool.should(clause -> clause.term(term -> term
                                    .field(initialsField)
                                    .value(keyword)
                            ));
                        }
                    } else {
                        bool.should(clause -> clause.prefix(prefix -> prefix
                                .field(exactField)
                                .value(keyword)
                        ));

                        bool.should(clause -> clause.prefix(prefix -> prefix
                                .field("searchSuffixes")
                                .value(keyword)
                        ));

                        if (initialsQuery) {
                            bool.should(clause -> clause.prefix(prefix -> prefix
                                    .field(initialsField)
                                    .value(keyword)
                            ));
                        }
                    }

                    return bool.minimumShouldMatch("1");
                }))
                .withPageable(PageRequest.of(0, LIMIT))
                .build();

        return operations.search(query, documentType)
                .getSearchHits()
                .stream()
                .map(SearchHit::getContent)
                .toList();
    }

    private boolean isInitialConsonantQuery(String keyword) {
        return keyword.codePoints()
                .allMatch(codePoint ->
                        KOREAN_INITIALS.indexOf(codePoint) >= 0
                );
    }

    private String normalize(String rawKeyword) {
        if (rawKeyword == null) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of("keyword", "검색어를 입력해 주세요.")
            );
        }

        String nfcKeyword = Normalizer.normalize(
                rawKeyword,
                Normalizer.Form.NFC
        ).trim().toLowerCase(Locale.ROOT);

        String keyword = isInitialConsonantQuery(nfcKeyword)
                ? nfcKeyword
                : Normalizer.normalize(
                nfcKeyword,
                Normalizer.Form.NFKC
        );

        if (keyword.isBlank()
                || keyword.codePointCount(0, keyword.length())
                > MAX_KEYWORD_LENGTH) {
            throw new BusinessException(
                    ErrorCode.INVALID_INPUT,
                    Map.of("keyword", "검색어는 1~50자로 입력해 주세요.")
            );
        }

        return keyword;
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null
                ? List.of()
                : List.copyOf(values);
    }
}