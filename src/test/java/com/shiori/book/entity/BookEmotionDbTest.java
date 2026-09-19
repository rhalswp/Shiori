package com.shiori.book.entity;

import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
@Transactional
class BookEmotionDbTest {

    @Autowired
    private EntityManager entityManager;
    @Autowired
    private GenreRepository genreRepository;
    @Autowired
    private EmotionRepository emotionRepository;

    @Test
    void savesBookEmotionByCompositeKey() {
        String isbn = "978" + UUID.randomUUID().toString().substring(0, 10);
        Book book = Book.create(isbn, "감정 도서", "작가", null, null, null,
                null, genreRepository.findAll().getFirst());
        Emotion emotion = emotionRepository.findAllByOrderByDisplayOrderAsc().getFirst();
        entityManager.persist(book);
        BookEmotion score = BookEmotion.create(book, emotion);

        // 영속성 캐시를 비운 뒤 두 외래 키로 다시 조회해 복합키 매핑을 검증한다.
        entityManager.persist(score);
        entityManager.flush();
        entityManager.clear();
        BookEmotion saved = entityManager.find(BookEmotion.class,
                new BookEmotionId(book.getId(), emotion.getId()));

        assertNotNull(saved);
        assertEquals(book.getId(), saved.getBook().getId());
        assertEquals(emotion.getId(), saved.getEmotion().getId());
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getReviewRatio()));
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getMergedScore()));
        assertNotNull(saved.getUpdatedAt());
    }
}
