package com.shiori.ai.service;

import com.shiori.ai.config.AiReviewProperties;
import com.shiori.ai.config.GeminiProperties;
import com.shiori.book.entity.BookAnalysisStatus;
import com.shiori.book.repository.BookRepository;
import com.shiori.emotion.entity.Emotion;
import com.shiori.emotion.repository.EmotionRepository;
import com.shiori.user.entity.User;
import com.shiori.user.entity.UserRole;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AiReviewBatchServiceTest {

    private static final Map<Long, String> EMOTIONS =
            Map.of(1L, "위로");

    @Mock
    private AiReviewProperties properties;

    @Mock
    private GeminiProperties geminiProperties;

    @Mock
    private UserRepository userRepository;

    @Mock
    private BookRepository bookRepository;

    @Mock
    private EmotionRepository emotionRepository;

    @Mock
    private AiReviewExecutionService executionService;

    @Mock
    private User account;

    @Mock
    private Emotion emotion;

    private AiReviewBatchService service;

    @BeforeEach
    void setUp() {
        service = new AiReviewBatchService(
                properties,
                geminiProperties,
                userRepository,
                bookRepository,
                emotionRepository,
                executionService
        );
    }

    @Test
    void countsSuccessFailureAndSkippedBooks() {
        stubReadyBatch(false, List.of(10L, 11L, 12L));

        when(executionService.execute(10L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SUCCESS);
        when(executionService.execute(11L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.FAILED);
        when(executionService.execute(12L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SKIPPED);

        assertThat(service.execute(false)).isEqualTo(
                new AiReviewBatchService.BatchResult(
                        3, 1, 1, 1, 0, false
                )
        );

        var order = inOrder(executionService);
        order.verify(executionService).execute(10L, false, EMOTIONS);
        order.verify(executionService).execute(11L, false, EMOTIONS);
        order.verify(executionService).execute(12L, false, EMOTIONS);

        verify(bookRepository).findAiReviewCandidateIds(
                List.of(BookAnalysisStatus.PENDING),
                PageRequest.of(0, 3)
        );
    }

    @Test
    void stopsBeforeCallingRemainingBooks() {
        stubReadyBatch(false, List.of(10L, 11L, 12L));

        when(executionService.execute(10L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SUCCESS);
        when(executionService.execute(11L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.STOPPED);

        assertThat(service.execute(false)).isEqualTo(
                new AiReviewBatchService.BatchResult(
                        3, 1, 1, 0, 1, true
                )
        );

        verify(executionService, never())
                .execute(12L, false, EMOTIONS);
    }

    @Test
    void selectsFailedBooksForExplicitRetry() {
        stubReadyBatch(true, List.of(10L));

        when(executionService.execute(10L, true, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SUCCESS);

        assertThat(service.execute(true).success()).isEqualTo(1);

        verify(bookRepository).findAiReviewCandidateIds(
                List.of(BookAnalysisStatus.FAILED),
                PageRequest.of(0, 3)
        );
        verify(executionService).execute(10L, true, EMOTIONS);
    }

    @Test
    void returnsEmptySummaryWhenThereAreNoCandidates() {
        stubReadyBatch(false, List.of());

        assertThat(service.execute(false)).isEqualTo(
                new AiReviewBatchService.BatchResult(
                        0, 0, 0, 0, 0, false
                )
        );

        verifyNoInteractions(executionService);
    }

    @Test
    void rejectsNonAiAccountBeforeReadingCandidates() {
        stubSettings();

        when(userRepository.findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.of(account));
        when(account.getRole()).thenReturn(UserRole.USER);

        assertThrows(IllegalStateException.class,
                () -> service.execute(false));

        verifyNoInteractions(
                bookRepository,
                emotionRepository,
                executionService
        );
    }

    @Test
    void executesOnlySpecifiedBookWithoutQueryingBatchCandidates() {
        stubReadyAccountAndEmotions();
        when(bookRepository.existsById(42L)).thenReturn(true);
        when(executionService.execute(42L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SUCCESS);

        assertThat(service.execute(false, 42L)).isEqualTo(
                new AiReviewBatchService.BatchResult(1, 1, 0, 0, 0, false)
        );

        verify(bookRepository).existsById(42L);
        verifyNoMoreInteractions(bookRepository);
        verify(executionService).execute(42L, false, EMOTIONS);
        verifyNoMoreInteractions(executionService);
    }

    @Test
    void passesRetryFlagForSpecifiedBook() {
        stubReadyAccountAndEmotions();
        when(bookRepository.existsById(42L)).thenReturn(true);
        when(executionService.execute(42L, true, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SUCCESS);

        assertThat(service.execute(true, 42L).success()).isEqualTo(1);

        verify(executionService).execute(42L, true, EMOTIONS);
    }

    @Test
    void countsSpecifiedBookAsSkippedWhenClaimRejectsItsState() {
        stubReadyAccountAndEmotions();
        when(bookRepository.existsById(42L)).thenReturn(true);
        when(executionService.execute(42L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SKIPPED);

        assertThat(service.execute(false, 42L)).isEqualTo(
                new AiReviewBatchService.BatchResult(1, 0, 0, 1, 0, false)
        );
    }

    @Test
    void rejectsMissingSpecifiedBookBeforeCallingGeneration() {
        stubReadyAccount();
        when(bookRepository.existsById(42L)).thenReturn(false);

        assertThrows(IllegalArgumentException.class,
                () -> service.execute(false, 42L));

        verifyNoInteractions(emotionRepository, executionService);
    }

    @Test
    void rejectsInvalidSpecifiedBookIdBeforeReadingDatabase() {
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(false, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> service.execute(false, -1L));

        verifyNoInteractions(
                properties, userRepository, bookRepository,
                emotionRepository, executionService
        );
    }

    private void stubSettings() {
        when(properties.enabled()).thenReturn(true);

        when(geminiProperties.enabled()).thenReturn(true);
        when(geminiProperties.apiKey()).thenReturn("test-key");
        when(geminiProperties.model()).thenReturn("test-model");

        when(properties.requestsPerMinute()).thenReturn(1);
        when(properties.maxBooks()).thenReturn(3);
        when(properties.maxRetries()).thenReturn(1);
        when(properties.accountId()).thenReturn(1L);
    }

    private void stubReadyBatch(
            boolean retryFailed,
            List<Long> bookIds
    ) {
        stubReadyAccountAndEmotions();

        BookAnalysisStatus status = retryFailed
                ? BookAnalysisStatus.FAILED
                : BookAnalysisStatus.PENDING;

        when(bookRepository.findAiReviewCandidateIds(
                List.of(status),
                PageRequest.of(0, 3)
        )).thenReturn(bookIds);
    }

    private void stubReadyAccount() {
        stubSettings();

        when(userRepository.findByIdAndDeletedAtIsNull(1L))
                .thenReturn(Optional.of(account));
        when(account.getRole()).thenReturn(UserRole.AI);
    }

    private void stubReadyAccountAndEmotions() {
        stubReadyAccount();

        when(emotionRepository.findAllByOrderByDisplayOrderAsc())
                .thenReturn(List.of(emotion));
        when(emotion.getId()).thenReturn(1L);
        when(emotion.getName()).thenReturn("위로");
    }

    @Test
    void stopsBatchAndCountsDeferredBookAsUnprocessed() {
        stubReadyBatch(false, List.of(10L, 11L, 12L));

        when(executionService.execute(10L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.SUCCESS);
        when(executionService.execute(11L, false, EMOTIONS))
                .thenReturn(AiReviewExecutionService.Result.DEFERRED);

        assertThat(service.execute(false)).isEqualTo(
                new AiReviewBatchService.BatchResult(
                        3, 1, 0, 0, 2, true
                )
        );

        var order = inOrder(executionService);
        order.verify(executionService).execute(10L, false, EMOTIONS);
        order.verify(executionService).execute(11L, false, EMOTIONS);
        verifyNoMoreInteractions(executionService);
    }
}
