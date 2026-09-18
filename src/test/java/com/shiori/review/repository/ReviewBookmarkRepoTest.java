package com.shiori.review.repository;

import com.shiori.review.entity.Review;
import com.shiori.review.entity.ReviewBookmark;
import com.shiori.review.entity.ReviewBookmarkId;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class ReviewBookmarkRepoTest {

    @Autowired
    private ReviewBookmarkRepository bookmarkRepository;
    @Autowired
    private ReviewRepository reviewRepository;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void duplicateInsertKeepsOneBookmark() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User author = userRepository.saveAndFlush(User.createLocal(
                "author-" + suffix + "@example.com", "encoded-password",
                "author-" + suffix, (short) 2000, Gender.NONE, 5));
        User reader = userRepository.saveAndFlush(User.createLocal(
                "saver-" + suffix + "@example.com", "encoded-password",
                "saver-" + suffix, (short) 2000, Gender.NONE, 5));
        Review review = reviewRepository.saveAndFlush(Review.draft(author));

        assertEquals(1, bookmarkRepository.insertIfAbsent(reader.getId(), review.getId()));
        assertEquals(0, bookmarkRepository.insertIfAbsent(reader.getId(), review.getId()));
        assertEquals(1, bookmarkRepository.count());
        ReviewBookmark saved = bookmarkRepository.findById(
                new ReviewBookmarkId(reader.getId(), review.getId())).orElseThrow();
        assertNotNull(saved.getCreatedAt());
    }

    @Test
    void savesAndFindsBookmarkByUserAndReview() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User author = userRepository.saveAndFlush(User.createLocal(
                "bookmark-" + suffix + "@example.com", "encoded-password",
                "bookmark-" + suffix, (short) 2000, Gender.NONE, 5));
        User reader = userRepository.saveAndFlush(User.createLocal(
                "reader-" + suffix + "@example.com", "encoded-password",
                "reader-" + suffix, (short) 2000, Gender.NONE, 5));
        Review review = reviewRepository.saveAndFlush(Review.draft(author));
        ReviewBookmarkId id = new ReviewBookmarkId(reader.getId(), review.getId());

        bookmarkRepository.saveAndFlush(ReviewBookmark.create(reader, review));
        entityManager.clear();

        ReviewBookmark saved = bookmarkRepository.findById(id).orElseThrow();
        assertEquals(reader.getId(), saved.getUser().getId());
        assertEquals(review.getId(), saved.getReview().getId());
        assertNotNull(saved.getCreatedAt());
        assertTrue(bookmarkRepository.existsById(id));
        assertFalse(bookmarkRepository.existsById(
                new ReviewBookmarkId(author.getId(), review.getId())));
    }
}
