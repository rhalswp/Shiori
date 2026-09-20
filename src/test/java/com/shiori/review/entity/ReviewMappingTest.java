package com.shiori.review.entity;

import com.shiori.book.entity.Book;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.User;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class ReviewMappingTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private EmotionRepository emotionRepository;

    @Test
    void connectsExistingBookToDraft() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User author = User.createLocal("book-draft-" + suffix + "@example.com",
                "encoded-password", "book-" + suffix, (short) 2000, Gender.NONE, 5);
        Book book = Book.create("978" + suffix, "선택한 도서", "작가", null,
                null, null, null, genreRepository.findAll().getFirst());
        entityManager.persist(author);
        entityManager.persist(book);
        Review draft = Review.draft(author);
        draft.changeDraftBook(book);
        entityManager.persist(draft);

        // DB에서 다시 읽어도 임시글과 선택한 도서의 연결이 유지되는지 확인한다.
        entityManager.flush();
        entityManager.clear();
        Review saved = entityManager.find(Review.class, draft.getId());
        assertEquals(ReviewStatus.DRAFT, saved.getStatus());
        assertEquals(book.getId(), saved.getBook().getId());
    }
    @Test
    void savesDraftTextWithoutPublishFields() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User author = User.createLocal("text-" + suffix + "@example.com",
                "encoded-password", "text-" + suffix, (short) 2000, Gender.NONE, 5);
        entityManager.persist(author);
        Review draft = Review.draft(author);
        draft.writeDraftText("읽다 만 책", "나중에 이어서 작성할 본문");
        entityManager.persist(draft);

        // DB에서 다시 읽어도 임시글 상태와 입력한 글 내용이 유지되는지 확인한다.
        entityManager.flush();
        entityManager.clear();
        Review saved = entityManager.find(Review.class, draft.getId());
        assertEquals(ReviewStatus.DRAFT, saved.getStatus());
        assertEquals("읽다 만 책", saved.getTitle());
        assertEquals("나중에 이어서 작성할 본문", saved.getContent());
    }
    @Test
    void savesReviewWithEmotionAndHashtag() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        User author = User.createLocal("review-" + suffix + "@example.com",
                "encoded-password", "review-" + suffix, (short) 2000, Gender.NONE, 5);
        Book book = Book.create("978" + suffix, "리뷰 대상 도서", "작가", null,
                null, null, null, genreRepository.findAll().getFirst());
        Emotion emotion = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst();
        Hashtag tag = Hashtag.create("리뷰태그-" + suffix);
        entityManager.persist(author);
        entityManager.persist(book);
        entityManager.persist(tag);
        Review review = Review.draft(author);
        review.writeDraft(book, "임시 리뷰", "본문", (short) 8,
                Set.of(emotion), Set.of(tag), null);

        // 영속성 캐시를 비운 뒤 리뷰와 감정·해시태그 연결을 DB에서 다시 확인한다.
        entityManager.persist(review);
        entityManager.flush();
        entityManager.clear();
        Review saved = entityManager.find(Review.class, review.getId());

        assertEquals(ReviewStatus.DRAFT, saved.getStatus());
        assertEquals("임시 리뷰", saved.getTitle());
        assertEquals((short) 8, saved.getRating());
        assertEquals(book.getId(), saved.getBook().getId());
        assertEquals(emotion.getId(), saved.getEmotions().iterator().next().getId());
        assertEquals(tag.getId(), saved.getHashtags().iterator().next().getId());
        assertNotNull(saved.getCreatedAt());
    }
}
