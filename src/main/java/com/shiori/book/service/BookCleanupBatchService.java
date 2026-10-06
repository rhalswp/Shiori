package com.shiori.book.service;

import com.shiori.book.repository.BookCleanupRepository;
import com.shiori.book.support.LibraryNaruBookMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Service
@RequiredArgsConstructor
@Slf4j
public class BookCleanupBatchService {

    private final BookCleanupRepository cleanupRepository;
    private final BookAuthorCleanupService authorService;
    private final BookContentsCleanupService contentsService;
    private final LibraryNaruBookMapper mapper;

    // 전체 배치를 하나의 트랜잭션으로 묶지 않고 각 clean 호출에서 도서별로 커밋한다.
    public void cleanAuthors() {
        int updated = 0;
        int skipped = 0;

        for (var candidate : cleanupRepository.findAuthorCandidates()) {
            String before = candidate.getAuthor();

            if (authorService.clean(candidate.getId(), before)) {
                updated++;
                log.info("저자 정제 반영: bookId={}, isbn={}, title={}, 기존={}, 정제={}",
                        candidate.getId(), candidate.getIsbn(), candidate.getTitle(),
                        before, mapper.normalizeAuthor(before));
            } else {
                skipped++;
            }
        }

        log.info("저자 정제 완료: 반영={}, 제외·변경 없음={}", updated, skipped);
    }

    public void cleanContents() {
        int updated = 0;
        int skipped = 0;

        for (var candidate : cleanupRepository.findContentsCandidates()) {
            if (contentsService.clean(candidate.getId(), candidate.getContents())) {
                updated++;
                log.info("책소개 정제 반영: bookId={}, title={}",
                        candidate.getId(), candidate.getTitle());
            } else {
                skipped++;
            }
        }

        log.info("책소개 정제 완료: 반영={}, 제외·변경 없음={}", updated, skipped);
    }

    @Transactional(readOnly = true)
    public void previewAuthors() {
        var candidates = cleanupRepository.findAuthorCandidates();
        int changed = 0;

        for (var candidate : candidates) {
            String before = candidate.getAuthor();
            String after = mapper.normalizeAuthor(before);

            if (!Objects.equals(before, after)) {
                changed++;
                log.info("저자 정제 미리보기: bookId={}, isbn={}, title={}, 기존={}, 정제={}",
                        candidate.getId(), candidate.getIsbn(), candidate.getTitle(),
                        before, after);
            }
        }

        log.info("저자 정제 미리보기 완료: 전체={}, 변경 대상={}, DB 변경 없음",
                candidates.size(), changed);
    }
}
