package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.BookEmotion;
import com.shiori.book.repository.BookEmotionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationBookEmotionService {

    private final BookEmotionRepository bookEmotionRepository;

    public Map<Long, Map<Long, Double>> loadVectors(List<Book> books) {
        if (books.isEmpty()) {
            return Map.of();
        }

        List<Long> bookIds = books.stream()
                .map(Book::getId)
                .toList();

        Map<Long, Map<Long, Double>> vectors = new HashMap<>();
        for (BookEmotion bookEmotion
                : bookEmotionRepository.findByBook_IdIn(bookIds)) {
            vectors.computeIfAbsent(
                    bookEmotion.getId().getBookId(),
                    ignored -> new HashMap<>()
            ).put(
                    bookEmotion.getId().getEmotionId(),
                    bookEmotion.getMergedScore().doubleValue()
            );
        }

        return vectors;
    }
}