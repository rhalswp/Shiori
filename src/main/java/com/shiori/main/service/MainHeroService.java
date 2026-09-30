package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.book.repository.BookRepository;
import com.shiori.main.repository.MainBestBookRepository;
import com.shiori.main.repository.MainHeroBookRepository;
import com.shiori.main.repository.MainHeroCommonSnapshot;
import com.shiori.main.repository.MainHeroDailySelectionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.function.Supplier;

import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.genre.repository.GenreRepository;
import com.shiori.main.dto.response.MainHeroCommonResponse;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MainHeroService {

    private static final ZoneId SEOUL_ZONE = ZoneId.of("Asia/Seoul");

    private final MainHeroBookRepository heroBookRepository;

    private final MainHeroDailySelectionRepository dailySelectionRepository;

    private final MainBestBookRepository bestBookRepository;

    private final BookRepository bookRepository;

    private final EmotionRepository emotionRepository;

    private final GenreRepository genreRepository;

    public List<Book> findRecentlyReadCandidates() {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        return heroBookRepository.findRecentlyReadCandidates(
                today.minusDays(6).atStartOfDay(SEOUL_ZONE).toOffsetDateTime(),
                today.plusDays(1).atStartOfDay(SEOUL_ZONE).toOffsetDateTime()
        );
    }

    public Optional<Long> selectDailyGenreId() {
        return selectDailyId("genre", 17, heroBookRepository::findEligibleGenreIds);
    }

    public Optional<Long> selectDailyEmotionId() {
        return selectDailyId("emotion", 31, heroBookRepository::findEligibleEmotionIds);
    }

    private Optional<Long> selectDailyId(
            String type,
            long salt,
            Supplier<List<Long>> candidates
    ) {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        Optional<Long> saved = dailySelectionRepository.find(type, today);
        if (saved.isPresent()) {
            return saved;
        }

        List<Long> ids = candidates.get();
        if (ids.isEmpty()) {
            return Optional.empty();
        }

        int index = new Random(today.toEpochDay() ^ salt).nextInt(ids.size());
        Long selectedId = dailySelectionRepository.saveIfAbsent(
                type, today, ids.get(index)
        );

        return Optional.of(selectedId);
    }

    public List<Book> findDailyGenreCandidates() {
        return selectDailyGenreId()
                .map(bestBookRepository::findTop10ByGenreId)
                .orElseGet(List::of);
    }

    public List<Book> findDailyEmotionCandidates() {
        return selectDailyEmotionId()
                .map(bestBookRepository::findTop10ByEmotionId)
                .orElseGet(List::of);
    }

    public MainHeroCommonSelection selectCommonBooks() {
        Set<Long> usedBookIds = new HashSet<>();

        Optional<Book> recentlyRead =
                firstUnused(findRecentlyReadCandidates(), usedBookIds);

        Optional<MainHeroCommonSelection.ThemedBook> emotion =
                selectDailyEmotionId().flatMap(emotionId ->
                        firstUnused(
                                bestBookRepository.findTop10ByEmotionId(emotionId),
                                usedBookIds
                        ).map(book ->
                                new MainHeroCommonSelection.ThemedBook(emotionId, book)
                        )
                );

        Optional<MainHeroCommonSelection.ThemedBook> genre =
                selectDailyGenreId().flatMap(genreId ->
                        firstUnused(
                                bestBookRepository.findTop10ByGenreId(genreId),
                                usedBookIds
                        ).map(book ->
                                new MainHeroCommonSelection.ThemedBook(genreId, book)
                        )
                );

        return new MainHeroCommonSelection(recentlyRead, emotion, genre);
    }

    private Optional<Book> firstUnused(List<Book> candidates, Set<Long> usedBookIds) {
        for (Book book : candidates) {
            if (usedBookIds.add(book.getId())) {
                return Optional.of(book);
            }
        }
        return Optional.empty();
    }

    public MainHeroCommonSelection getDailyCommonBooks() {
        LocalDate today = LocalDate.now(SEOUL_ZONE);

        MainHeroCommonSnapshot snapshot = dailySelectionRepository
                .findCommonSnapshot(today)
                .orElseGet(() -> dailySelectionRepository.saveCommonSnapshotIfAbsent(
                        today,
                        toSnapshot(selectCommonBooks())
                ));

        return fromSnapshot(snapshot);
    }

    private MainHeroCommonSnapshot toSnapshot(MainHeroCommonSelection selection) {
        return new MainHeroCommonSnapshot(
                selection.recentlyRead().map(Book::getId).orElse(null),
                selection.emotion()
                        .map(MainHeroCommonSelection.ThemedBook::themeId)
                        .orElse(null),
                selection.emotion()
                        .map(item -> item.book().getId())
                        .orElse(null),
                selection.genre()
                        .map(MainHeroCommonSelection.ThemedBook::themeId)
                        .orElse(null),
                selection.genre()
                        .map(item -> item.book().getId())
                        .orElse(null)
        );
    }

    private MainHeroCommonSelection fromSnapshot(MainHeroCommonSnapshot snapshot) {
        Optional<Book> recentlyRead = findBook(snapshot.recentlyReadBookId());

        Optional<MainHeroCommonSelection.ThemedBook> emotion =
                findBook(snapshot.emotionBookId())
                        .map(book -> new MainHeroCommonSelection.ThemedBook(
                                snapshot.emotionId(), book
                        ));

        Optional<MainHeroCommonSelection.ThemedBook> genre =
                findBook(snapshot.genreBookId())
                        .map(book -> new MainHeroCommonSelection.ThemedBook(
                                snapshot.genreId(), book
                        ));

        return new MainHeroCommonSelection(recentlyRead, emotion, genre);
    }

    private Optional<Book> findBook(Long bookId) {
        return bookId == null
                ? Optional.empty()
                : bookRepository.findById(bookId);
    }

    public MainHeroCommonResponse getCommonResponse() {
        MainHeroCommonSelection selection = getDailyCommonBooks();

        MainHeroCommonResponse.BookSummary recentlyRead = selection.recentlyRead()
                .map(this::toBookSummary)
                .orElse(null);

        MainHeroCommonResponse.ThemedBook emotion = selection.emotion()
                .flatMap(item -> emotionRepository.findById(item.themeId())
                        .map(theme -> new MainHeroCommonResponse.ThemedBook(
                                theme.getId(),
                                theme.getName(),
                                toBookSummary(item.book())
                        )))
                .orElse(null);

        MainHeroCommonResponse.ThemedBook genre = selection.genre()
                .flatMap(item -> genreRepository.findById(item.themeId())
                        .map(theme -> new MainHeroCommonResponse.ThemedBook(
                                theme.getId(),
                                theme.getName(),
                                toBookSummary(item.book())
                        )))
                .orElse(null);

        return new MainHeroCommonResponse(recentlyRead, emotion, genre);
    }

    private MainHeroCommonResponse.BookSummary toBookSummary(Book book) {
        return new MainHeroCommonResponse.BookSummary(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getThumbnailUrl()
        );
    }
}