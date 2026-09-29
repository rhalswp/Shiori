package com.shiori.search.service;

import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.search.dto.request.IntegratedSearchType;
import com.shiori.search.dto.response.BookSearchResponse;
import com.shiori.search.dto.response.IntegratedReviewSearchItemResponse;
import com.shiori.search.dto.response.IntegratedSearchCountResponse;
import com.shiori.search.dto.response.IntegratedSearchPageResponse;
import com.shiori.search.dto.response.IntegratedSearchResponse;
import com.shiori.search.dto.response.IntegratedUserSearchItemResponse;
import com.shiori.search.dto.response.RelatedSearchItemResponse;
import com.shiori.search.document.HashtagSearchDocument;
import com.shiori.search.dto.response.HashtagSearchItemResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class IntegratedSearchService {

    private static final int RELATED_LIMIT = 5;

    private static final long MAX_RESULT_WINDOW = 10_000L;

    private static final String KOREAN_INITIALS =
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";

    private final ElasticsearchOperations operations;
    private final BookSearchService bookSearchService;

    public IntegratedSearchService(
            ElasticsearchOperations operations,
            BookSearchService bookSearchService
    ) {
        this.operations = operations;
        this.bookSearchService = bookSearchService;
    }

    public IntegratedSearchResponse search(
            String rawKeyword,
            IntegratedSearchType type,
            List<Long> genreIds,
            List<Long> emotionIds,
            String rawSort,
            int page,
            int size
    ) {
        validatePage(page, size);

        IntegratedSearchType searchType =
                type == null
                        ? IntegratedSearchType.BOOK
                        : type;

        if (searchType == IntegratedSearchType.BOOK
                || searchType == IntegratedSearchType.REVIEW) {
            validateIds(genreIds);
            validateIds(emotionIds);
        }

        String keyword = normalizeRequired(rawKeyword);

        if (keyword.startsWith("#")) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        IntegratedSearchCountResponse counts =
                countResults(keyword);

        List<RelatedSearchItemResponse> related =
                findRelatedResults(keyword);

        Object result =
                switch (searchType) {
                    case BOOK -> bookSearchService.search(
                            keyword,
                            genreIds,
                            emotionIds,
                            rawSort,
                            page,
                            size
                    );
                    case REVIEW -> searchReviews(
                            keyword,
                            genreIds,
                            emotionIds,
                            rawSort,
                            page,
                            size
                    );
                    case USER -> searchUsers(
                            keyword,
                            rawSort,
                            page,
                            size
                    );
                    case HASHTAG -> searchHashtags(
                            keyword,
                            page,
                            size
                    );

                };

        return new IntegratedSearchResponse(
                keyword,
                counts,
                related,
                result
        );
    }

    private IntegratedSearchCountResponse countResults(
            String keyword
    ) {
        long bookCount =
                operations.search(
                        buildBookQuery(
                                keyword,
                                false,
                                null,
                                null,
                                PageRequest.of(0, 1)
                        ),
                        BookSearchDocument.class
                ).getTotalHits();

        long reviewCount =
                operations.search(
                        buildReviewQuery(
                                keyword,
                                false,
                                null,
                                null,
                                PageRequest.of(0, 1),
                                "RELEVANCE"
                        ),
                        ReviewSearchDocument.class
                ).getTotalHits();

        long userCount =
                operations.search(
                        buildUserQuery(
                                keyword,
                                false,
                                PageRequest.of(0, 1),
                                "RELEVANCE"
                        ),
                        UserSearchDocument.class
                ).getTotalHits();

        long hashtagCount =
                operations.search(
                        buildHashtagQuery(
                                keyword,
                                false,
                                PageRequest.of(0, 1)
                        ),
                        HashtagSearchDocument.class
                ).getTotalHits();

        return new IntegratedSearchCountResponse(
                bookCount,
                reviewCount,
                userCount,
                hashtagCount
        );
    }

    private List<RelatedSearchItemResponse> findRelatedResults(
            String keyword
    ) {
        List<RelatedSearchItemResponse> related =
                new ArrayList<>();

        SearchHits<BookSearchDocument> books =
                operations.search(
                        buildBookQuery(
                                keyword,
                                false,
                                null,
                                null,
                                PageRequest.of(0, RELATED_LIMIT)
                        ),
                        BookSearchDocument.class
                );

        for (SearchHit<BookSearchDocument> hit :
                books.getSearchHits()) {
            BookSearchDocument book = hit.getContent();

            related.add(
                    new RelatedSearchItemResponse(
                            IntegratedSearchType.BOOK,
                            book.getId(),
                            book.getTitle()
                    )
            );
        }

        if (related.size() < RELATED_LIMIT) {
            SearchHits<ReviewSearchDocument> reviews =
                    operations.search(
                            buildReviewQuery(
                                    keyword,
                                    false,
                                    null,
                                    null,
                                    PageRequest.of(
                                            0,
                                            RELATED_LIMIT
                                    ),
                                    "RELEVANCE"
                            ),
                            ReviewSearchDocument.class
                    );

            for (SearchHit<ReviewSearchDocument> hit :
                    reviews.getSearchHits()) {
                if (related.size() >= RELATED_LIMIT) {
                    break;
                }

                ReviewSearchDocument review =
                        hit.getContent();

                related.add(
                        new RelatedSearchItemResponse(
                                IntegratedSearchType.REVIEW,
                                review.getId(),
                                review.getTitle()
                        )
                );
            }
        }

        return related;
    }

    private BookSearchResponse searchBooks(
            String keyword,
            List<Long> genreIds,
            List<Long> emotionIds,
            String sort,
            int page,
            int size
    ) {
        return bookSearchService.search(
                keyword,
                genreIds,
                emotionIds,
                sort,
                page,
                size
        );
    }

    private IntegratedSearchPageResponse searchReviews(
            String keyword,
            List<Long> genreIds,
            List<Long> emotionIds,
            String sort,
            int page,
            int size
    ) {
        Pageable pageable =
                createReviewPageable(
                        page,
                        size,
                        sort
                );

        SearchHits<ReviewSearchDocument> hits =
                operations.search(
                        buildReviewQuery(
                                keyword,
                                false,
                                genreIds,
                                emotionIds,
                                pageable,
                                sort
                        ),
                        ReviewSearchDocument.class
                );

        List<IntegratedReviewSearchItemResponse> content =
                hits.getSearchHits()
                        .stream()
                        .map(SearchHit::getContent)
                        .map(review ->
                                new IntegratedReviewSearchItemResponse(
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
                                        safeList(review.getHashtags()),
                                        review.getPublishedAt(),
                                        safeInt(review.getLikeCount()),
                                        safeInt(review.getViewCount())
                                )
                        )
                        .toList();

        return toPageResponse(
                content,
                hits.getTotalHits(),
                page,
                size
        );
    }

    private IntegratedSearchPageResponse searchUsers(
            String keyword,
            String sort,
            int page,
            int size
    ) {
        Pageable pageable =
                createUserPageable(
                        page,
                        size,
                        sort
                );

        SearchHits<UserSearchDocument> hits =
                operations.search(
                        buildUserQuery(
                                keyword,
                                false,
                                pageable,
                                sort
                        ),
                        UserSearchDocument.class
                );

        List<IntegratedUserSearchItemResponse> content =
                hits.getSearchHits()
                        .stream()
                        .map(SearchHit::getContent)
                        .map(user ->
                                new IntegratedUserSearchItemResponse(
                                        user.getId(),
                                        user.getNickname(),
                                        user.getProfileImageUrl(),
                                        safeInt(
                                                user.getFollowerCount()
                                        ),
                                        safeInt(
                                                user.getReviewViewCount()
                                        )
                                )
                        )
                        .toList();

        return toPageResponse(
                content,
                hits.getTotalHits(),
                page,
                size
        );
    }

    private IntegratedSearchPageResponse searchHashtags(
            String keyword,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(
                page,
                size,
                Sort.by(
                        Sort.Order.desc("usageCount"),
                        Sort.Order.asc("id")
                )
        );

        SearchHits<HashtagSearchDocument> hits =
                operations.search(
                        buildHashtagQuery(
                                keyword,
                                false,
                                pageable
                        ),
                        HashtagSearchDocument.class
                );

        List<HashtagSearchItemResponse> content =
                hits.getSearchHits()
                        .stream()
                        .map(SearchHit::getContent)
                        .map(hashtag ->
                                new HashtagSearchItemResponse(
                                        hashtag.getId(),
                                        hashtag.getName(),
                                        hashtag.getUsageCount()
                                )
                        )
                        .toList();

        return toPageResponse(
                content,
                hits.getTotalHits(),
                page,
                size
        );
    }


    private NativeQuery buildBookQuery(
            String keyword,
            boolean exact,
            List<Long> genreIds,
            List<Long> emotionIds,
            Pageable pageable
    ) {
        NativeQueryBuilder builder =
                NativeQuery.builder()
                        .withPageable(pageable);

        builder.withQuery(root -> root.bool(bool -> {
            addKeywordClauses(
                    bool,
                    keyword,
                    exact,
                    new String[]{
                            "titleExact",
                            "authorExact"
                    },
                    new String[]{
                            "titleInitials",
                            "authorInitials"
                    }
            );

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
        }));

        return builder.build();
    }

    private NativeQuery buildHashtagQuery(
            String keyword,
            boolean exact,
            Pageable pageable
    ) {
        NativeQueryBuilder builder =
                NativeQuery.builder()
                        .withPageable(pageable);

        builder.withQuery(root -> root.bool(bool -> {
            addKeywordClauses(
                    bool,
                    keyword,
                    exact,
                    new String[]{
                            "nameExact"
                    },
                    new String[]{}
            );

            return bool;
        }));

        return builder.build();
    }

    private NativeQuery buildReviewQuery(
            String keyword,
            boolean exact,
            List<Long> genreIds,
            List<Long> emotionIds,
            Pageable pageable,
            String sort
    ) {
        NativeQueryBuilder builder =
                NativeQuery.builder()
                        .withPageable(pageable);

        builder.withQuery(root -> root.bool(bool -> {
            addKeywordClauses(
                    bool,
                    keyword,
                    exact,
                    new String[]{
                            "titleExact"
                    },
                    new String[]{
                            "titleInitials"
                    }
            );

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
        }));

        return builder.build();
    }

    private NativeQuery buildUserQuery(
            String keyword,
            boolean exact,
            Pageable pageable,
            String sort
    ) {
        NativeQueryBuilder builder =
                NativeQuery.builder()
                        .withPageable(pageable);

        builder.withQuery(root -> root.bool(bool -> {
            addKeywordClauses(
                    bool,
                    keyword,
                    exact,
                    new String[]{
                            "nicknameExact"
                    },
                    new String[]{
                            "nicknameInitials"
                    }
            );

            return bool;
        }));

        return builder.build();
    }


    private void addKeywordClauses(
            BoolQuery.Builder bool,
            String keyword,
            boolean exact,
            String[] exactFields,
            String[] initialsFields
    ) {
        boolean initialsQuery = isInitialConsonantQuery(keyword);

        for (String field : exactFields) {
            if (exact) {
                bool.should(clause -> clause.term(term -> term
                        .field(field)
                        .value(keyword)
                ));
            } else {
                bool.should(clause -> clause.term(term -> term
                        .field(field)
                        .value(keyword)
                        .boost(8.0f)
                ));
                bool.should(clause -> clause.prefix(prefix -> prefix
                        .field(field)
                        .value(keyword)
                        .boost(3.0f)
                ));
            }
        }

        if (!exact) {
            bool.should(clause -> clause.prefix(prefix -> prefix
                    .field("searchSuffixes")
                    .value(keyword)
                    .boost(2.0f)
            ));

            if (exactFields.length == 2) {
                bool.should(clause -> clause.prefix(prefix -> prefix
                        .field("authorSearchSuffixes")
                        .value(keyword)
                        .boost(2.0f)
                ));
            }
        }

        if (initialsQuery) {
            for (String field : initialsFields) {
                if (exact) {
                    bool.should(clause -> clause.term(term -> term
                            .field(field)
                            .value(keyword)
                    ));
                } else {
                    bool.should(clause -> clause.term(term -> term
                            .field(field)
                            .value(keyword)
                            .boost(6.0f)
                    ));
                    bool.should(clause -> clause.prefix(prefix -> prefix
                            .field(field)
                            .value(keyword)
                            .boost(2.0f)
                    ));
                }
            }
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

        List<FieldValue> values =
                ids.stream()
                        .map(id -> FieldValue.of(id.longValue()))
                        .toList();

        bool.filter(clause -> clause.terms(terms ->
                terms
                        .field(field)
                        .terms(value -> value.value(values))
        ));
    }

    private Pageable createReviewPageable(
            int page,
            int size,
            String rawSort
    ) {
        String sort =
                rawSort == null || rawSort.isBlank()
                        ? "RELEVANCE"
                        : rawSort.trim().toUpperCase(Locale.ROOT);

        return switch (sort) {
            case "LATEST" -> PageRequest.of(
                    page,
                    size,
                    Sort.by(
                            Sort.Order.desc("publishedAt")
                    )
            );
            case "POPULAR" -> PageRequest.of(
                    page,
                    size,
                    Sort.by(
                            Sort.Order.desc("likeCount")
                    )
            );
            case "VIEW" -> PageRequest.of(
                    page,
                    size,
                    Sort.by(
                            Sort.Order.desc("viewCount")
                    )
            );
            default -> PageRequest.of(page, size);
        };
    }

    private Pageable createUserPageable(
            int page,
            int size,
            String rawSort
    ) {
        String sort =
                rawSort == null || rawSort.isBlank()
                        ? "RELEVANCE"
                        : rawSort.trim().toUpperCase(Locale.ROOT);

        return switch (sort) {
            case "POPULAR" -> PageRequest.of(
                    page,
                    size,
                    Sort.by(
                            Sort.Order.desc("followerCount")
                    )
            );
            case "VIEW" -> PageRequest.of(
                    page,
                    size,
                    Sort.by(
                            Sort.Order.desc("reviewViewCount")
                    )
            );
            default -> PageRequest.of(page, size);
        };
    }

    private <T> IntegratedSearchPageResponse toPageResponse(
            List<T> content,
            long totalElements,
            int page,
            int size
    ) {
        int totalPages =
                totalElements == 0
                        ? 0
                        : (int) Math.ceil(
                        (double) totalElements / size
                );

        boolean first = page == 0;
        boolean last = totalPages == 0
                || page >= totalPages - 1;

        return new IntegratedSearchPageResponse(
                content,
                page,
                size,
                totalElements,
                totalPages,
                first,
                last
        );
    }


    private boolean isInitialConsonantQuery(String keyword) {
        return !keyword.isBlank()
                && keyword.codePoints().allMatch(codePoint ->
                KOREAN_INITIALS.indexOf(codePoint) >= 0
        );
    }

    private String normalizeRequired(String rawKeyword) {
        if (rawKeyword == null) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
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
                || keyword.codePointCount(0, keyword.length()) > 50) {
            throw new BusinessException(ErrorCode.INVALID_INPUT);
        }

        return keyword;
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

    private String toInitials(String value) {
        String normalized =
                Normalizer.normalize(
                                value.trim(),
                                Normalizer.Form.NFC
                        )
                        .toLowerCase(Locale.ROOT);

        StringBuilder result = new StringBuilder();

        for (char character : normalized.toCharArray()) {
            if (character >= '가' && character <= '힣') {
                int syllableIndex = character - '가';
                int initialIndex = syllableIndex / (21 * 28);

                result.append(
                        KOREAN_INITIALS.charAt(initialIndex)
                );
            } else if (!Character.isWhitespace(character)) {
                result.append(character);
            }
        }

        return result.toString();
    }

    private List<String> safeList(List<String> values) {
        return values == null
                ? List.of()
                : List.copyOf(values);
    }

    private int safeInt(Integer value) {
        return value == null ? 0 : value;
    }
}