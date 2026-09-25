package com.shiori.search.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.review.repository.ReviewRepository;
import com.shiori.search.document.BookSearchDocument;
import com.shiori.search.document.ReviewSearchDocument;
import com.shiori.search.document.UserSearchDocument;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHitsIterator;
import org.springframework.data.elasticsearch.core.document.Document;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class SearchIndexService {

    private static final String KOREAN_INITIALS =
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";

    private final ElasticsearchOperations operations;
    private final BookRepository bookRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    public SearchIndexService(
            ElasticsearchOperations operations,
            BookRepository bookRepository,
            ReviewRepository reviewRepository,
            UserRepository userRepository
    ) {
        this.operations = operations;
        this.bookRepository = bookRepository;
        this.reviewRepository = reviewRepository;
        this.userRepository = userRepository;
    }

    public boolean ensureIndices() {
        boolean changed = false;
        changed |= ensureIndex(BookSearchDocument.class);
        changed |= ensureIndex(ReviewSearchDocument.class);
        changed |= ensureIndex(UserSearchDocument.class);
        return changed;
    }

    @Transactional(
            readOnly = true,
            propagation = Propagation.REQUIRES_NEW
    )
    public void syncUser(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .ifPresentOrElse(
                        user -> operations.save(toUserDocument(user)),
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

    @Transactional(readOnly = true)
    public void reindexAll() {
        ensureIndices();

        List<Review> publishedReviews =
                reviewRepository.findSearchableReviews(
                        ReviewStatus.PUBLISHED
                );
        List<Book> books = bookRepository.findAll();
        List<User> activeUsers = userRepository.findActiveUsers();

        Map<Long, Map<String, Integer>> bookHashtagCounts =
                collectBookHashtags(publishedReviews);

        for (Book book : books) {
            operations.save(
                    new BookSearchDocument(
                            book.getId(),
                            book.getTitle(),
                            normalize(book.getTitle()),
                            toInitials(book.getTitle()),
                            book.getAuthor(),
                            book.getPublisher(),
                            book.getThumbnailUrl(),
                            topHashtags(
                                    bookHashtagCounts.get(book.getId())
                            ),
                            SearchSuffixes.from(book.getTitle())
                    )
            );
        }

        for (Review review : publishedReviews) {
            operations.save(toReviewDocument(review));
        }

        for (User user : activeUsers) {
            operations.save(toUserDocument(user));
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
                SearchSuffixes.from(review.getTitle())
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
            return indexOperations.createWithMapping();
        }

        Map<String, Object> mapping = indexOperations.getMapping();
        Object properties = mapping.get("properties");

        if (properties instanceof Map<?, ?> fields
                && fields.containsKey("searchSuffixes")) {
            return false;
        }

        boolean updated = indexOperations.putMapping(
                Document.parse(
                        "{\"properties\":{\"searchSuffixes\":{\"type\":\"keyword\"}}}"
                )
        );

        if (!updated) {
            throw new IllegalStateException(
                    "Failed to add searchSuffixes mapping: "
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

    private UserSearchDocument toUserDocument(User user) {
        return new UserSearchDocument(
                user.getId(),
                user.getNickname(),
                normalize(user.getNickname()),
                toInitials(user.getNickname()),
                user.getProfileImageUrl(),
                SearchSuffixes.from(user.getNickname())
        );
    }
}