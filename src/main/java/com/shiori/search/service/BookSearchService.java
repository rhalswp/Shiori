package com.shiori.search.service;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.dto.request.BookSearchSort;
import com.shiori.search.dto.response.BookSearchItemResponse;
import com.shiori.search.dto.response.BookSearchResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

@Service
public class BookSearchService {

    private static final int MAX_KEYWORD_LENGTH = 50;

    private static final long MAX_RESULT_WINDOW = 10_000L;

    private static final String KOREAN_INITIALS =
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";

    private final ElasticsearchOperations operations;

    public BookSearchService(
            ElasticsearchOperations operations
    ) {
        this.operations = operations;
    }

    public BookSearchResponse search(
            String rawKeyword,
            List<Long> genreIds,
            List<Long> emotionIds,
            String rawSort,
            int page,
            int size
    ) {
        validatePage(page, size);
        validateIds(genreIds);
        validateIds(emotionIds);

        String keyword = normalizeOptional(rawKeyword);

        if (keyword.startsWith("#")) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        BookSearchSort sort = parseSort(
                rawSort,
                keyword.isBlank()
        );

        Pageable pageable = createPageable(
                page,
                size,
                sort
        );

        SearchHits<BookSearchDocument> hits =
                operations.search(
                        buildQuery(
                                keyword,
                                genreIds,
                                emotionIds,
                                pageable
                        ),
                        BookSearchDocument.class
                );

        return toResponse(hits, page, size);
    }

    private NativeQuery buildQuery(
            String keyword,
            List<Long> genreIds,
            List<Long> emotionIds,
            Pageable pageable
    ) {
        return NativeQuery.builder()
                .withPageable(pageable)
                .withQuery(root -> root.bool(bool -> {
                    if (!keyword.isBlank()) {
                        addKeywordClauses(bool, keyword);
                    }

                    addTermsFilter(
                            bool,
                            "genreId",
                            genreIds
                    );
                    addTermsFilter(
                            bool,
                            "emotionIds",
                            emotionIds
                    );

                    return bool;
                }))
                .build();
    }

    private void addKeywordClauses(
            BoolQuery.Builder bool,
            String keyword
    ) {
        bool.should(clause -> clause.term(term -> term
                .field("titleExact")
                .value(keyword)
                .boost(8.0f)
        ));

        bool.should(clause -> clause.term(term -> term
                .field("authorExact")
                .value(keyword)
                .boost(7.0f)
        ));

        bool.should(clause -> clause.prefix(prefix -> prefix
                .field("titleExact")
                .value(keyword)
                .boost(4.0f)
        ));

        bool.should(clause -> clause.prefix(prefix -> prefix
                .field("authorExact")
                .value(keyword)
                .boost(3.0f)
        ));

        bool.should(clause -> clause.prefix(prefix -> prefix
                .field("searchSuffixes")
                .value(keyword)
                .boost(2.0f)
        ));

        bool.should(clause -> clause.prefix(prefix -> prefix
                .field("authorSearchSuffixes")
                .value(keyword)
                .boost(2.0f)
        ));

        if (isInitialConsonantQuery(keyword)) {
            bool.should(clause -> clause.term(term -> term
                    .field("titleInitials")
                    .value(keyword)
                    .boost(7.0f)
            ));

            bool.should(clause -> clause.term(term -> term
                    .field("authorInitials")
                    .value(keyword)
                    .boost(6.0f)
            ));

            bool.should(clause -> clause.prefix(prefix -> prefix
                    .field("titleInitials")
                    .value(keyword)
                    .boost(3.0f)
            ));

            bool.should(clause -> clause.prefix(prefix -> prefix
                    .field("authorInitials")
                    .value(keyword)
                    .boost(2.0f)
            ));
        }

        bool.minimumShouldMatch("1");
    }

    private void addTermsFilter(
            BoolQuery.Builder bool,
            String field,
            List<Long> ids
    ) {
        if (ids == null || ids.isEmpty()) {
            return;
        }

        List<FieldValue> values = ids.stream()
                .map(id -> FieldValue.of(id.longValue()))
                .toList();

        bool.filter(clause -> clause.terms(terms -> terms
                .field(field)
                .terms(value -> value.value(values))
        ));
    }

    private Pageable createPageable(
            int page,
            int size,
            BookSearchSort sort
    ) {
        if (sort == BookSearchSort.POPULAR) {
            return PageRequest.of(
                    page,
                    size,
                    Sort.by(
                            Sort.Order.desc("reviewCount"),
                            Sort.Order.desc("id")
                    )
            );
        }

        if (sort == BookSearchSort.VIEW) {
            return PageRequest.of(
                    page,
                    size,
                    Sort.by(
                            Sort.Order.desc("viewCount"),
                            Sort.Order.desc("id")
                    )
            );
        }

        return PageRequest.of(page, size);
    }

    private BookSearchResponse toResponse(
            SearchHits<BookSearchDocument> hits,
            int page,
            int size
    ) {
        long totalElements = hits.getTotalHits();

        int totalPages = totalElements == 0
                ? 0
                : (int) Math.ceil(
                (double) totalElements / size
        );

        List<BookSearchItemResponse> content =
                hits.getSearchHits()
                        .stream()
                        .map(hit -> BookSearchItemResponse.from(
                                hit.getContent()
                        ))
                        .toList();

        boolean first = page == 0;
        boolean last = totalPages == 0
                || page >= totalPages - 1;

        return new BookSearchResponse(
                content,
                page,
                size,
                totalElements,
                totalPages,
                first,
                last
        );
    }

    private BookSearchSort parseSort(
            String rawSort,
            boolean keywordBlank
    ) {
        if (rawSort == null || rawSort.isBlank()) {
            return keywordBlank
                    ? BookSearchSort.POPULAR
                    : BookSearchSort.RELEVANCE;
        }

        try {
            return BookSearchSort.valueOf(
                    rawSort.trim().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException exception) {
            return keywordBlank
                    ? BookSearchSort.POPULAR
                    : BookSearchSort.RELEVANCE;
        }
    }

    private void validatePage(int page, int size) {
        if (page < 0
                || size < 1
                || size > 50
                || ((long) page + 1L) * size > MAX_RESULT_WINDOW) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private void validateIds(List<Long> ids) {
        if (ids == null) {
            return;
        }

        if (ids.stream().anyMatch(id ->
                id == null || id <= 0
        )) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }
    }

    private String normalizeOptional(String rawKeyword) {
        if (rawKeyword == null) {
            return "";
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

        if (keyword.codePointCount(0, keyword.length())
                > MAX_KEYWORD_LENGTH) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        return keyword;
    }

    private boolean isInitialConsonantQuery(String keyword) {
        return !keyword.isBlank()
                && keyword.codePoints().allMatch(codePoint ->
                KOREAN_INITIALS.indexOf(codePoint) >= 0
        );
    }
}