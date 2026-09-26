package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.main.dto.response.BestBookResponse;
import com.shiori.main.dto.response.BestBooksResponse;
import com.shiori.main.repository.MainBestBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MainBestBookService {

    private final MainBestBookRepository bestBookRepository;

    public BestBooksResponse getByGenre(Long genreId) {
        return toResponse(bestBookRepository.findTop10ByGenreId(genreId));
    }

    public BestBooksResponse getByEmotion(Long emotionId) {
        return toResponse(bestBookRepository.findTop10ByEmotionId(emotionId));
    }

    private BestBooksResponse toResponse(List<Book> books) {
        List<BestBookResponse> responses = books.stream()
                .map(book -> new BestBookResponse(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getThumbnailUrl(),
                        averageRating(book),
                        book.getRatingCount(),
                        book.getReviewCount(),
                        book.getWishCount()
                ))
                .toList();

        return new BestBooksResponse(responses);
    }

    private BigDecimal averageRating(Book book) {
        if (book.getRatingCount() == 0) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(book.getRatingSum())
                .divide(
                        BigDecimal.valueOf(book.getRatingCount()),
                        2,
                        RoundingMode.HALF_UP
                );
    }
}