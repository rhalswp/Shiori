package com.shiori.ai.service;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.config.GeminiProperties;
import com.shiori.book.entity.BookAnalysisStatus;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiReviewBatchService {

    private final AiReviewProperties properties;
    private final GeminiProperties geminiProperties;
    private final UserRepository userRepository;
    private final BookRepository bookRepository;
    private final EmotionRepository emotionRepository;
    private final AiReviewExecutionService executionService;

    @Transactional(propagation = Propagation.NEVER)
    public BatchResult execute(boolean retryFailed) {
        return execute(retryFailed, null);
    }

    @Transactional(propagation = Propagation.NEVER)
    public BatchResult execute(boolean retryFailed, Long selectedBookId) {
        if (selectedBookId != null && selectedBookId <= 0) {
            throw new IllegalArgumentException("도서 ID는 양수여야 합니다.");
        }

        validateSettingsAndAccount();

        List<Long> bookIds = findCandidateIds(retryFailed, selectedBookId);

        Map<Long, String> emotions = emotionRepository
                .findAllByOrderByDisplayOrderAsc()
                .stream()
                .collect(Collectors.toMap(
                        Emotion::getId,
                        Emotion::getName
                ));

        if (emotions.isEmpty()) {
            throw new IllegalStateException(
                    "AI 리뷰 생성에 사용할 감정 데이터가 없습니다."
            );
        }

        int success = 0;
        int failed = 0;
        int skipped = 0;
        boolean stopped = false;

        for (Long bookId : bookIds) {
            AiReviewExecutionService.Result result =
                    executionService.execute(
                            bookId,
                            retryFailed,
                            emotions
                    );

            switch (result) {
                case SUCCESS -> success++;
                case FAILED -> failed++;
                case SKIPPED -> skipped++;
                case STOPPED -> {
                    failed++;
                    stopped = true;
                }
                case DEFERRED -> stopped = true;
            }

            if (stopped) {
                log.warn(
                        "AI 리뷰 배치 중단: bookId={}, API 설정 또는 호출 제한을 확인해 주세요.",
                        bookId
                );
                break;
            }
        }

        int unprocessed = bookIds.size() - success - failed - skipped;

        BatchResult result = new BatchResult(
                bookIds.size(),
                success,
                failed,
                skipped,
                unprocessed,
                stopped
        );

        log.info(
                "AI 리뷰 배치 완료: 대상={}, 성공={}, 실패={}, 제외={}, 미처리={}, 중단={}",
                result.total(),
                result.success(),
                result.failed(),
                result.skipped(),
                result.unprocessed(),
                result.stopped()
        );

        return result;
    }

    private List<Long> findCandidateIds(boolean retryFailed, Long selectedBookId) {
        if (selectedBookId != null) {
            if (!bookRepository.existsById(selectedBookId)) {
                throw new IllegalArgumentException("지정한 도서를 찾을 수 없습니다.");
            }

            // 처리 가능한 상태인지는 잠금 안에서 claim이 다시 확인한다.
            return List.of(selectedBookId);
        }

        BookAnalysisStatus status = retryFailed
                ? BookAnalysisStatus.FAILED
                : BookAnalysisStatus.PENDING;

        return bookRepository.findAiReviewCandidateIds(
                List.of(status),
                PageRequest.of(0, properties.maxBooks())
        );
    }

    private void validateSettingsAndAccount() {
        if (!properties.enabled()) {
            throw new IllegalStateException(
                    "AI 리뷰 생성 기능이 비활성화되어 있습니다."
            );
        }

        if (!geminiProperties.enabled()
                || geminiProperties.apiKey() == null
                || geminiProperties.apiKey().isBlank()
                || geminiProperties.model() == null
                || geminiProperties.model().isBlank()
                || properties.requestsPerMinute() <= 0
                || properties.maxBooks() <= 0
                || properties.maxRetries() < 0) {
            throw new IllegalStateException(
                    "Gemini 활성화 여부, 모델, API 키, 호출 제한과 처리 개수 설정을 확인해 주세요."
            );
        }

        Long accountId = properties.accountId();

        if (accountId == null || accountId <= 0) {
            throw new IllegalStateException(
                    "AI 계정 ID를 설정해 주세요."
            );
        }

        var account = userRepository
                .findByIdAndDeletedAtIsNull(accountId)
                .orElseThrow(() -> new IllegalStateException(
                        "사용 가능한 AI 계정을 찾을 수 없습니다."
                ));

        if (account.getRole() != UserRole.AI) {
            throw new IllegalStateException(
                    "지정한 계정이 AI 전용 계정이 아닙니다."
            );
        }
    }

    public record BatchResult(
            int total,
            int success,
            int failed,
            int skipped,
            int unprocessed,
            boolean stopped
    ) {
    }
}
