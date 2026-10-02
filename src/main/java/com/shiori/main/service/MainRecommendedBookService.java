package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.main.dto.response.RecommendedBookResponse;
import com.shiori.main.dto.response.RecommendedBooksResponse;
import com.shiori.main.repository.DailyRecommendedBookRepository;
import com.shiori.main.repository.MainRecommendedBookRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class MainRecommendedBookService {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");
    private static final int HISTORY_DAYS = 7;
    private static final int DISPLAY_LIMIT = 4;
    private final BookRepository detailRepository;

    private final MainRecommendedBookRepository bookRepository;
    private final DailyRecommendedBookRepository dailyRepository;

    public List<Long> getTodayBookIds() {
        return getBookIds(LocalDate.now(SEOUL_ZONE));
    }

    private List<Long> getBookIds(LocalDate day) {
        return dailyRepository.find(day)
                .orElseGet(() -> selectAndSave(day));
    }

    public RecommendedBooksResponse getTodayBooks() {
        LocalDate today = LocalDate.now(SEOUL_ZONE);
        List<Long> selectedIds = getBookIds(today);

        if (selectedIds.isEmpty()) {
            return new RecommendedBooksResponse(today, List.of());
        }

        Map<Long, Book> booksById = detailRepository.findAllById(selectedIds)
                .stream()
                .collect(Collectors.toMap(
                        Book::getId,
                        Function.identity()
                ));

        List<RecommendedBookResponse> books = selectedIds.stream()
                .map(booksById::get)
                .filter(Objects::nonNull)
                .map(book -> new RecommendedBookResponse(
                        book.getId(),
                        book.getTitle(),
                        book.getAuthor(),
                        book.getThumbnailUrl()
                ))
                .toList();

        return new RecommendedBooksResponse(today, books);
    }

    private List<Long> selectAndSave(LocalDate today) {
        Set<Long> recentlySelectedIds = new HashSet<>();

        for (int daysAgo = 1; daysAgo <= HISTORY_DAYS; daysAgo++) {
            dailyRepository.find(today.minusDays(daysAgo))
                    .ifPresent(recentlySelectedIds::addAll);
        }

        List<Long> candidates = new ArrayList<>(
                bookRepository.findEligibleBookIds()
        );
        candidates.removeIf(recentlySelectedIds::contains);
        Collections.shuffle(candidates);

        List<Long> selectedIds = candidates.stream()
                .limit(DISPLAY_LIMIT)
                .toList();

        return dailyRepository.saveIfAbsent(today, selectedIds);
    }
}