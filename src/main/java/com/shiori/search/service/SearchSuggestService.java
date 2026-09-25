package com.shiori.search.service;

import co.elastic.clients.elasticsearch._types.FieldValue;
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
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

@Service
public class SearchSuggestService {

    private static final int LIMIT = 2;

    private static final String KOREAN_INITIALS =
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";

    private final ElasticsearchOperations operations;

    public SearchSuggestService(ElasticsearchOperations operations) {
        this.operations = operations;
    }

    public SearchSuggestResponse suggest(String rawKeyword) {
        String keyword = normalize(rawKeyword);

        if (keyword.startsWith("#")) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        List<BookSearchDocument> bookDocuments =
                exactThenRelated(
                        BookSearchDocument.class,
                        "titleExact",
                        "titleInitials",
                        keyword,
                        BookSearchDocument::getId
                );

        List<ReviewSearchDocument> reviewDocuments =
                searchReviews(keyword, bookDocuments);

        List<UserSearchDocument> userDocuments =
                exactThenRelated(
                        UserSearchDocument.class,
                        "nicknameExact",
                        "nicknameInitials",
                        keyword,
                        UserSearchDocument::getId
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
                users,
                List.of()
        );
    }

    private <T> List<T> exactThenRelated(
            Class<T> documentType,
            String exactField,
            String initialsField,
            String keyword,
            Function<T, Long> idGetter
    ) {
        List<T> exact = searchField(
                documentType,
                exactField,
                initialsField,
                keyword,
                true
        );

        if (!exact.isEmpty()) {
            return exact;
        }

        return searchField(
                documentType,
                exactField,
                initialsField,
                keyword,
                false
        );
    }

    private <T> List<T> searchField(
            Class<T> documentType,
            String exactField,
            String initialsField,
            String keyword,
            boolean exact
    ) {
        String keywordInitials = toInitials(keyword);

        NativeQueryBuilder builder = NativeQuery.builder()
                .withPageable(PageRequest.of(0, LIMIT));

        builder.withQuery(root -> root.bool(bool -> {
            if (exact) {
                bool.should(clause -> clause.term(term -> term
                        .field(exactField)
                        .value(keyword)
                ));

                if (!keywordInitials.isBlank()) {
                    bool.should(clause -> clause.term(term -> term
                            .field(initialsField)
                            .value(keywordInitials)
                    ));
                }
            } else {
                bool.should(clause -> clause.wildcard(wildcard -> wildcard
                        .field(exactField)
                        .value("*" + escapeWildcard(keyword) + "*")
                ));

                if (!keywordInitials.isBlank()) {
                    bool.should(clause -> clause.wildcard(wildcard ->
                            wildcard
                                    .field(initialsField)
                                    .value(
                                            "*"
                                                    + escapeWildcard(keywordInitials)
                                                    + "*"
                                    )
                    ));
                }
            }

            return bool.minimumShouldMatch("1");
        }));

        return operations.search(
                        builder.build(),
                        documentType
                )
                .getSearchHits()
                .stream()
                .map(SearchHit::getContent)
                .toList();
    }

    private List<ReviewSearchDocument> searchReviews(
            String keyword,
            List<BookSearchDocument> books
    ) {
        String keywordInitials = toInitials(keyword);

        List<Long> exactBookIds = books.stream()
                .filter(book ->
                        keyword.equals(book.getTitleExact())
                                || keywordInitials.equals(
                                book.getTitleInitials()
                        )
                )
                .map(BookSearchDocument::getId)
                .distinct()
                .toList();

        List<Long> relatedBookIds = books.stream()
                .map(BookSearchDocument::getId)
                .distinct()
                .toList();

        List<ReviewSearchDocument> exact =
                searchReviewDocuments(
                        keyword,
                        keywordInitials,
                        exactBookIds,
                        true
                );

        if (!exact.isEmpty()) {
            return exact;
        }

        return searchReviewDocuments(
                keyword,
                keywordInitials,
                relatedBookIds,
                false
        );
    }

    private List<ReviewSearchDocument> searchReviewDocuments(
            String keyword,
            String keywordInitials,
            List<Long> bookIds,
            boolean exact
    ) {
        NativeQuery query = NativeQuery.builder()
                .withQuery(root -> root.bool(bool -> {
                    if (exact) {
                        bool.should(clause -> clause.term(term -> term
                                .field("titleExact")
                                .value(keyword)
                        ));

                        if (!keywordInitials.isBlank()) {
                            bool.should(clause -> clause.term(term -> term
                                    .field("titleInitials")
                                    .value(keywordInitials)
                            ));
                        }
                    } else {
                        bool.should(clause -> clause.wildcard(wildcard ->
                                wildcard
                                        .field("titleExact")
                                        .value(
                                                "*"
                                                        + escapeWildcard(keyword)
                                                        + "*"
                                        )
                        ));

                        if (!keywordInitials.isBlank()) {
                            bool.should(clause -> clause.wildcard(wildcard ->
                                    wildcard
                                            .field("titleInitials")
                                            .value(
                                                    "*"
                                                            + escapeWildcard(
                                                            keywordInitials
                                                    )
                                                            + "*"
                                            )
                            ));
                        }
                    }

                    if (!bookIds.isEmpty()) {
                        List<FieldValue> values = bookIds.stream()
                                .map(id -> FieldValue.of(id.longValue()))
                                .toList();

                        bool.should(clause -> clause.terms(terms -> terms
                                .field("bookId")
                                .terms(field -> field.value(values))
                        ));
                    }

                    return bool.minimumShouldMatch("1");
                }))
                .withPageable(PageRequest.of(0, LIMIT))
                .build();

        return operations.search(
                        query,
                        ReviewSearchDocument.class
                )
                .getSearchHits()
                .stream()
                .map(SearchHit::getContent)
                .toList();
    }

    private <T> List<T> mergeById(
            List<T> exact,
            List<T> related,
            Function<T, Long> idGetter
    ) {
        LinkedHashMap<Long, T> merged = new LinkedHashMap<>();

        for (T document : exact) {
            merged.putIfAbsent(
                    idGetter.apply(document),
                    document
            );
        }

        for (T document : related) {
            if (merged.size() >= LIMIT) {
                break;
            }

            merged.putIfAbsent(
                    idGetter.apply(document),
                    document
            );
        }

        return List.copyOf(merged.values());
    }

    private String normalize(String rawKeyword) {
        if (rawKeyword == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        String keyword = Normalizer.normalize(
                rawKeyword,
                Normalizer.Form.NFC
        ).trim().toLowerCase(Locale.ROOT);

        if (keyword.isBlank()) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        return keyword;
    }

    private String toInitials(String value) {
        String normalized = Normalizer.normalize(
                value.trim(),
                Normalizer.Form.NFC
        ).toLowerCase(Locale.ROOT);

        StringBuilder result = new StringBuilder();

        for (char character : normalized.toCharArray()) {
            if (character >= '가' && character <= '힣') {
                int syllableIndex = character - '가';
                int initialIndex = syllableIndex / (21 * 28);
                result.append(KOREAN_INITIALS.charAt(initialIndex));
            } else if (!Character.isWhitespace(character)) {
                result.append(character);
            }
        }

        return result.toString();
    }

    private String escapeWildcard(String keyword) {
        return keyword
                .replace("\\", "\\\\")
                .replace("*", "\\*")
                .replace("?", "\\?");
    }

    private <T> List<T> safeList(List<T> values) {
        return values == null
                ? List.of()
                : List.copyOf(values);
    }
}