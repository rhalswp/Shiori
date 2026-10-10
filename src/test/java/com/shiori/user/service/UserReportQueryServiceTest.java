package com.shiori.user.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static com.shiori.user.support.UserReportFixtures.*;
import static org.assertj.core.api.Assertions.assertThat;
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
}
