package com.shiori.user.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.CannotSerializeTransactionException;
import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;

import java.util.Optional;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserReportQueryServiceTest {

    @Mock private UserReportStorageService storageService;
    @Mock private UserReportSummaryAsyncService asyncService;
    @InjectMocks private UserReportQueryService service;

    @Test
    void returnsStatisticsAndRequestsMissingComment() {
        var stored = new UserReportStorageService.StoredReport(10L, 20L, report());
        when(storageService.findOrRefresh(20L)).thenReturn(Optional.of(stored));
        assertThat(service.findReport(20L)).contains(stored.report());
        verify(asyncService).requestGeneration(stored);
    }

    @Test
    void doesNotRequestAnotherCommentForCompletedReport() {
        var stored = new UserReportStorageService.StoredReport(10L, 20L, report().withComment("해석"));
        when(storageService.findOrRefresh(20L)).thenReturn(Optional.of(stored));
        assertThat(service.findReport(20L)).isPresent();
        verifyNoInteractions(asyncService);
    }

    @Test
    void doesNotGenerateForInsufficientReviews() {
        when(storageService.findOrRefresh(20L)).thenReturn(Optional.empty());
        assertThat(service.findReport(20L)).isEmpty();
        verifyNoInteractions(asyncService);
    }

    @Test
    void retriesEntireTransactionAndSchedulesAiOnlyAfterSuccess() {
        var stored = new UserReportStorageService.StoredReport(10L, 20L, report());
        when(storageService.findOrRefresh(20L))
                .thenThrow(new CannotSerializeTransactionException("동시 생성 충돌"))
                .thenReturn(Optional.of(stored));
        assertThat(service.findReport(20L)).contains(stored.report());
        var order = inOrder(storageService, asyncService);
        order.verify(storageService, times(2)).findOrRefresh(20L);
        order.verify(asyncService).requestGeneration(stored);
    }

    @Test
    void stopsAfterThreeConflictsWithoutCallingAi() {
        when(storageService.findOrRefresh(20L))
                .thenThrow(new CannotSerializeTransactionException("동시 생성 충돌"));
        var exception = assertThrows(BusinessException.class, () -> service.findReport(20L));
        assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.TOO_MANY_REQUESTS);
        verify(storageService, times(3)).findOrRefresh(20L);
        verifyNoInteractions(asyncService);
    }

    @Test
    void doesNotRetryUnrelatedFailures() {
        when(storageService.findOrRefresh(20L)).thenThrow(new IllegalStateException("저장 실패"));
        assertThrows(IllegalStateException.class, () -> service.findReport(20L));
        verify(storageService).findOrRefresh(20L);
        verifyNoInteractions(asyncService);
    }
}
