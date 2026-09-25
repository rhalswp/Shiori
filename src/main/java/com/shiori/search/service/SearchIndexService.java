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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class SearchIndexService {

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

    public void ensureIndices() {
        ensureIndex(BookSearchDocument.class);
        ensureIndex(ReviewSearchDocument.class);
        ensureIndex(UserSearchDocument.class);
    }

    @Transactional(readOnly = true)
    public void syncUser(Long userId) {
        userRepository.findByIdAndDeletedAtIsNull(userId)
                .ifPresentOrElse(
                        user -> operations.save(
                                toUserDocument(user)
                        ),
                        () -> operations.delete(
                                userId.toString(),
                                UserSearchDocument.class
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

        Map<Long, Map<String, Integer>> bookHashtagCounts =
                collectBookHashtags(publishedReviews);

        for (Book book : bookRepository.findAll()) {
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
                            )
                    )
            );
        }

        for (Review review : publishedReviews) {
            Book book = review.getBook();
            User user = review.getUser();

            operations.save(
                    new ReviewSearchDocument(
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
                            user.getNickname(),
                            normalize(user.getNickname()),
                            review.getContent(),
                            review.getThumbnailUrl(),
                            review.getHashtags()
                                    .stream()
                                    .map(Hashtag::getName)
                                    .distinct()
                                    .sorted()
                                    .limit(5)
                                    .toList()
                    )
            );
        }

        for (User user : userRepository.findActiveUsers()) {
            operations.save(toUserDocument(user));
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

    private void ensureIndex(Class<?> documentType) {
        IndexOperations indexOperations =
                operations.indexOps(documentType);

        if (!indexOperations.exists()) {
            indexOperations.createWithMapping();
        }
    }

    private String normalize(String value) {
        return Normalizer.normalize(
                value,
                Normalizer.Form.NFKC
        ).trim().toLowerCase(Locale.ROOT);
    }

    private static final String KOREAN_INITIALS =
            "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ";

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
                user.getProfileImageUrl()
        );
    }
}