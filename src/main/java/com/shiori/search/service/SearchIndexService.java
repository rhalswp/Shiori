package com.shiori.search.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.repository.BookEmotionRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.genre.entity.Genre;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.search.document.HashtagSearchDocument;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHitsIterator;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SearchIndexService {

    private static final String KOREAN_INITIALS =
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";

    private static final BigDecimal EMOTION_FILTER_THRESHOLD =
            BigDecimal.valueOf(0.3);

    private final ElasticsearchOperations operations;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final BookEmotionRepository bookEmotionRepository;
    private final HashtagRepository hashtagRepository;

    public SearchIndexService(
            ElasticsearchOperations operations,
            BookRepository bookRepository,
            ReviewRepository reviewRepository,
            UserRepository userRepository,
            BookEmotionRepository bookEmotionRepository,
            HashtagRepository hashtagRepository
    ) {
        this.operations = operations;
        this.bookRepository = bookRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
        this.bookEmotionRepository = bookEmotionRepository;
        this.hashtagRepository = hashtagRepository;
    }

    public boolean ensureIndices() {
        boolean changed = false;

        changed |= ensureIndex(BookSearchDocument.class);
        changed |= ensureIndex(ReviewSearchDocument.class);
        changed |= ensureIndex(UserSearchDocument.class);
        changed |= ensureIndex(HashtagSearchDocument.class);

        return changed;
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public void syncUser(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .ifPresentOrElse(
                        user -> {
                            int reviewViewCount =
                                    reviewRepository
                                            .findSearchableReviewsByUserId(
                                                    ReviewStatus.PUBLISHED,
                                                    userId
                                            )
                                            .stream()
                                            .mapToInt(Review::getViewCount)
                                            .sum();

                            operations.save(
                                    toUserDocument(
                                            user,
                                            reviewViewCount
                                    )
                            );
                        },
                        () -> operations.delete(
                                userId.toString(),
                                UserSearchDocument.class
                        )
                );
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public void syncReviewAuthors(Long userId) {
        List<Review> reviews =
                reviewRepository.findSearchableReviewsByUserId(
                        ReviewStatus.PUBLISHED,
                        userId
                );

        for (Review review : reviews) {
            operations.save(toReviewDocument(review));
        }
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public void syncReview(Long reviewId) {
        reviewRepository.findSearchableReviewById(
                reviewId,
                ReviewStatus.PUBLISHED
        ).ifPresentOrElse(
                review -> operations.save(
                        toReviewDocument(review)
                ),
                () -> operations.delete(
                        reviewId.toString(),
                        ReviewSearchDocument.class
                )
        );
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public void syncHashtag(Long hashtagId) {
        hashtagRepository.findById(hashtagId)
                .ifPresentOrElse(
                        hashtag -> operations.save(
                                toHashtagDocument(hashtag)
                        ),
                        () -> operations.delete(
                                hashtagId.toString(),
                                HashtagSearchDocument.class
                        )
                );
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public void syncBook(Long bookId) {
        bookRepository.findById(bookId).ifPresentOrElse(
                book -> {
                    List<Review> publishedReviews =
                            reviewRepository
                                    .findSearchableReviewsByBookId(
                                            bookId,
                                            ReviewStatus.PUBLISHED
                                    );

                    Map<Long, Map<String, Integer>> hashtagCounts =
                            collectBookHashtags(publishedReviews);

                    List<Long> emotionIds =
                            bookEmotionRepository.findByBook_Id(bookId)
                                    .stream()
                                    .filter(bookEmotion ->
                                            bookEmotion.getMergedScore() != null
                                                    && bookEmotion
                                                    .getMergedScore()
                                                    .compareTo(
                                                            EMOTION_FILTER_THRESHOLD
                                                    ) >= 0
                                    )
                                    .map(bookEmotion ->
                                            bookEmotion.getId()
                                                    .getEmotionId()
                                    )
                                    .distinct()
                                    .toList();

                    String author = book.getAuthor();
                    Genre genre = book.getGenre();

                    operations.save(
                            new BookSearchDocument(
                                    book.getId(),
                                    book.getIsbn(),
                                    book.getTitle(),
                                    normalize(book.getTitle()),
                                    toInitials(book.getTitle()),
                                    author,
                                    author == null || author.isBlank()
                                            ? null
                                            : normalize(author),
                                    author == null || author.isBlank()
                                            ? null
                                            : toInitials(author),
                                    book.getPublisher(),
                                    book.getThumbnailUrl(),
                                    genre == null ? null : genre.getId(),
                                    genre == null ? null : genre.getName(),
                                    emotionIds,
                                    book.getReviewCount(),
                                    book.getRatingSum(),
                                    book.getRatingCount(),
                                    book.getWishCount(),
                                    book.getViewCount(),
                                    topHashtags(
                                            hashtagCounts.get(bookId)
                                    ),
                                    SearchSuffixes.from(book.getTitle()),
                                    SearchSuffixes.from(author)
                            )
                    );
                },
                () -> operations.delete(
                        bookId.toString(),
                        BookSearchDocument.class
                )
        );
    }

    @Transactional(readOnly = true)
    public void reindexAll() {
        ensureIndices();

        List<Review> publishedReviews =
                reviewRepository.findSearchableReviews(
                        ReviewStatus.PUBLISHED
                );
        List<Book> books = bookRepository.findAll();
        List<User> activeUsers = userRepository.findActiveUsers();
        List<Hashtag> hashtags = hashtagRepository.findAll();

        Map<Long, Map<String, Integer>> bookHashtagCounts =
                collectBookHashtags(publishedReviews);

        Map<Long, List<Long>> bookEmotionIds =
                collectSearchableEmotionIds();

        Map<Long, Integer> userReviewViewCounts =
                collectUserReviewViewCounts(publishedReviews);

        for (Book book : books) {
            String author = book.getAuthor();
            Genre genre = book.getGenre();

            operations.save(
                    new BookSearchDocument(
                            book.getId(),
                            book.getIsbn(),
                            book.getTitle(),
                            normalize(book.getTitle()),
                            toInitials(book.getTitle()),
                            author,
                            author == null || author.isBlank()
                                    ? null
                                    : normalize(author),
                            author == null || author.isBlank()
                                    ? null
                                    : toInitials(author),
                            book.getPublisher(),
                            book.getThumbnailUrl(),
                            genre == null ? null : genre.getId(),
                            genre == null ? null : genre.getName(),
                            bookEmotionIds.getOrDefault(
                                    book.getId(),
                                    List.of()
                            ),
                            book.getReviewCount(),
                            book.getRatingSum(),
                            book.getRatingCount(),
                            book.getWishCount(),
                            book.getViewCount(),
                            topHashtags(
                                    bookHashtagCounts.get(book.getId())
                            ),
                            SearchSuffixes.from(book.getTitle()),
                            SearchSuffixes.from(author)
                    )
            );
        }

        for (Review review : publishedReviews) {
            operations.save(toReviewDocument(review));
        }

        for (User user : activeUsers) {
            operations.save(
                    toUserDocument(
                            user,
                            userReviewViewCounts.getOrDefault(
                                    user.getId(),
                                    0
                            )
                    )
            );
        }

        for (Hashtag hashtag : hashtags) {
            operations.save(toHashtagDocument(hashtag));
        }

        deleteStaleDocuments(
                BookSearchDocument.class,
                books.stream()
                        .map(book -> book.getId().toString())
                        .collect(Collectors.toSet())
        );

        deleteStaleDocuments(
                ReviewSearchDocument.class,
                publishedReviews.stream()
                        .map(review -> review.getId().toString())
                        .collect(Collectors.toSet())
        );

        deleteStaleDocuments(
                UserSearchDocument.class,
                activeUsers.stream()
                        .map(user -> user.getId().toString())
                        .collect(Collectors.toSet())
        );

        deleteStaleDocuments(
                HashtagSearchDocument.class,
                hashtags.stream()
                        .map(hashtag ->
                                hashtag.getId().toString()
                        )
                        .collect(Collectors.toSet())
        );
    }

    private <T> void deleteStaleDocuments(
            Class<T> documentType,
            Set<String> validIds
    ) {
        try (SearchHitsIterator<T> hits =
                     operations.searchForStream(
                             Query.findAll(),
                             documentType
                     )) {
            while (hits.hasNext()) {
                String documentId = hits.next().getId();

                if (!validIds.contains(documentId)) {
                    operations.delete(documentId, documentType);
                }
            }
        }
    }

    private Map<Long, Integer> collectUserReviewViewCounts(
            List<Review> reviews
    ) {
        Map<Long, Integer> result = new HashMap<>();

        for (Review review : reviews) {
            if (review.getUser() == null) {
                continue;
            }

            result.merge(
                    review.getUser().getId(),
                    review.getViewCount(),
                    Integer::sum
            );
        }

        return result;
    }

    private Map<Long, List<Long>> collectSearchableEmotionIds() {
        Map<Long, Set<Long>> grouped = new HashMap<>();

        for (BookEmotion bookEmotion :
                bookEmotionRepository.findAllWithEmotion()) {
            if (bookEmotion.getMergedScore() == null
                    || bookEmotion.getMergedScore()
                    .compareTo(EMOTION_FILTER_THRESHOLD) < 0) {
                continue;
            }

            grouped.computeIfAbsent(
                    bookEmotion.getId().getBookId(),
                    ignored -> new LinkedHashSet<>()
            ).add(bookEmotion.getId().getEmotionId());
        }

        Map<Long, List<Long>> result = new HashMap<>();
        grouped.forEach((bookId, emotionIds) ->
                result.put(bookId, List.copyOf(emotionIds))
        );
        return result;
    }

    private Map<Long, Map<String, Integer>> collectBookHashtags(
            List<Review> reviews
    ) {
        Map<Long, Map<String, Integer>> result = new HashMap<>();

        for (Review review : reviews) {
            if (review.getBook() == null
                    || review.getHashtags() == null) {
                continue;
            }

            Map<String, Integer> counts =
                    result.computeIfAbsent(
                            review.getBook().getId(),
                            ignored -> new HashMap<>()
                    );

            review.getHashtags()
                    .stream()
                    .map(Hashtag::getName)
                    .filter(name -> name != null && !name.isBlank())
                    .distinct()
                    .forEach(name ->
                            counts.merge(name, 1, Integer::sum)
                    );
        }

        return result;
    }

    private ReviewSearchDocument toReviewDocument(Review review) {
        Book book = review.getBook();
        User user = review.getUser();

        String authorNickname = user.getDeletedAt() == null
                ? user.getNickname()
                : "탈퇴한 사용자";

        List<Long> emotionIds = review.getEmotions() == null
                ? List.of()
                : review.getEmotions()
                .stream()
                .map(emotion -> emotion.getId())
                .toList();

        return new ReviewSearchDocument(
                review.getId(),
                review.getTitle(),
                normalize(review.getTitle()),
                toInitials(review.getTitle()),
                book.getId(),
                book.getTitle(),
                normalize(book.getTitle()),
                toInitials(book.getTitle()),
                book.getAuthor(),
                book.getPublisher(),
                book.getThumbnailUrl(),
                authorNickname,
                normalize(authorNickname),
                review.getContent(),
                review.getThumbnailUrl(),
                review.getHashtags()
                        .stream()
                        .map(Hashtag::getName)
                        .distinct()
                        .sorted()
                        .limit(5)
                        .toList(),
                SearchSuffixes.from(review.getTitle()),
                book.getGenre() == null
                        ? null
                        : book.getGenre().getId(),
                emotionIds,
                review.getPublishedAt(),
                review.getLikeCount(),
                review.getViewCount()
        );
    }

    private List<String> topHashtags(
            Map<String, Integer> hashtagCounts
    ) {
        if (hashtagCounts == null) {
            return List.of();
        }

        return hashtagCounts.entrySet()
                .stream()
                .sorted(
                        Comparator
                                .<Map.Entry<String, Integer>>comparingInt(
                                        Map.Entry::getValue
                                )
                                .reversed()
                                .thenComparing(Map.Entry::getKey)
                )
                .limit(5)
                .map(Map.Entry::getKey)
                .toList();
    }

    private boolean ensureIndex(Class<?> documentType) {
        IndexOperations indexOperations =
                operations.indexOps(documentType);

        if (!indexOperations.exists()) {
            if (!indexOperations.createWithMapping()) {
                throw new IllegalStateException(
                        "Failed to create search index: "
                                + documentType.getSimpleName()
                );
            }
            return true;
        }

        Map<String, Object> mapping = indexOperations.getMapping();
        Object properties = mapping == null
                ? null
                : mapping.get("properties");

        Map<?, ?> fields = properties instanceof Map<?, ?> existing
                ? existing
                : Map.of();

        List<String> requiredFields;
        String mappingJson;

        if (documentType == BookSearchDocument.class) {
            requiredFields = List.of(
                    "searchSuffixes",
                    "isbn",
                    "authorExact",
                    "authorInitials",
                    "authorSearchSuffixes",
                    "genreId",
                    "genreName",
                    "emotionIds",
                    "reviewCount",
                    "ratingSum",
                    "ratingCount",
                    "wishCount",
                    "viewCount"
            );

            mappingJson = """
                    {
                      "properties": {
                        "searchSuffixes": {"type": "keyword"},
                        "isbn": {"type": "keyword"},
                        "authorExact": {"type": "keyword"},
                        "authorInitials": {"type": "keyword"},
                        "authorSearchSuffixes": {"type": "keyword"},
                        "genreId": {"type": "long"},
                        "genreName": {"type": "keyword"},
                        "emotionIds": {"type": "long"},
                        "reviewCount": {"type": "integer"},
                        "ratingSum": {"type": "integer"},
                        "ratingCount": {"type": "integer"},
                        "wishCount": {"type": "integer"},
                        "viewCount": {"type": "integer"}
                      }
                    }
                    """;
        } else if (documentType == ReviewSearchDocument.class) {
            requiredFields = List.of(
                    "searchSuffixes",
                    "genreId",
                    "emotionIds",
                    "publishedAt",
                    "likeCount",
                    "viewCount"
            );

            mappingJson = """
                    {
                      "properties": {
                        "searchSuffixes": {"type": "keyword"},
                        "genreId": {"type": "long"},
                        "emotionIds": {"type": "long"},
                        "publishedAt": {"type": "date"},
                        "likeCount": {"type": "integer"},
                        "viewCount": {"type": "integer"}
                      }
                    }
                    """;
        } else if (documentType == UserSearchDocument.class) {
            requiredFields = List.of(
                    "searchSuffixes",
                    "followerCount",
                    "reviewViewCount"
            );

            mappingJson = """
                    {
                      "properties": {
                        "searchSuffixes": {"type": "keyword"},
                        "followerCount": {"type": "integer"},
                        "reviewViewCount": {"type": "integer"}
                      }
                    }
                    """;
        } else if (documentType == HashtagSearchDocument.class) {
            requiredFields = List.of(
                    "nameExact",
                    "searchSuffixes",
                    "usageCount"
            );

            mappingJson = """
                    {
                      "properties": {
                        "nameExact": {"type": "keyword"},
                        "searchSuffixes": {"type": "keyword"},
                        "usageCount": {"type": "integer"}
                      }
                    }
                    """;
        } else {
            throw new IllegalArgumentException(
                    "Unsupported search document: "
                            + documentType.getName()
            );
        }

        if (requiredFields.stream().allMatch(fields::containsKey)) {
            return false;
        }

        boolean updated = indexOperations.putMapping(
                Document.parse(mappingJson)
        );

        if (!updated) {
            throw new IllegalStateException(
                    "Failed to update search index mapping: "
                            + documentType.getSimpleName()
            );
        }

        return true;
    }

    private String normalize(String value) {
        return Normalizer.normalize(
                value,
                Normalizer.Form.NFKC
        ).trim().toLowerCase(Locale.ROOT);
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

    private HashtagSearchDocument toHashtagDocument(
            Hashtag hashtag
    ) {
        return new HashtagSearchDocument(
                hashtag.getId(),
                hashtag.getName(),
                normalize(hashtag.getName()),
                SearchSuffixes.from(hashtag.getName()),
                hashtag.getUsageCount()
        );
    }

    private UserSearchDocument toUserDocument(
            User user,
            int reviewViewCount
    ) {
        return new UserSearchDocument(
                user.getId(),
                user.getNickname(),
                normalize(user.getNickname()),
                toInitials(user.getNickname()),
                user.getProfileImageUrl(),
                SearchSuffixes.from(user.getNickname()),
                user.getFollowerCount(),
                reviewViewCount
        );
    }
}