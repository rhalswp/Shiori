package com.shiori.book.service;

import com.shiori.book.entity.Book;
import com.shiori.book.entity.ShelfStatus;
import com.shiori.book.repository.BookReportRepository;
import com.shiori.book.repository.BookRepository;
import com.shiori.global.exception.BusinessException;
import com.shiori.review.entity.ReviewStatus;
import com.shiori.user.entity.Gender;
import com.shiori.user.entity.UserRole;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookReportStatsServiceTest {

    @Mock private BookRepository bookRepository;
    @Mock private BookReportRepository reportRepository;
    @InjectMocks private BookReportStatsService service;

    @Test
    void hidesReaderDistributionsBelowFiveReaders() {
        stubBook();
        var insufficient = mock(BookReportRepository.ReaderGroup.class);
        when(insufficient.getReaderCount()).thenReturn(4L);
        when(reportRepository.findReaderGroups(10L, ShelfStatus.READ, UserRole.AI))
                .thenReturn(List.of(insufficient));
        var report = service.findReport(10L);
        assertThat(report.readerAnalysis().sampleSize()).isEqualTo(4);
        assertThat(report.readerAnalysis().ageGroups()).isEmpty();
        assertThat(report.readerAnalysis().ageGenderGroups()).isEmpty();
        assertThat(report.pages()).containsExactly(
                com.shiori.book.dto.response.BookReportResponse.Page.DATA_COLLECTING);
    }

    @Test
    void buildsJointGroupsAndDoesNotCombineSeparateMarginalWinners() {
        stubBook();
        var groups = List.of(
                reader(30, Gender.FEMALE, 3), reader(20, Gender.MALE, 2)
        );
        when(reportRepository.findReaderGroups(10L, ShelfStatus.READ, UserRole.AI))
                .thenReturn(groups);
        var readers = service.findReport(10L).readerAnalysis();
        assertThat(readers.sampleSize()).isEqualTo(5);
        assertThat(readers.primaryGroups()).hasSize(1);
        assertThat(readers.primaryGroups().getFirst().ageGroup()).isEqualTo("30대");
        assertThat(readers.primaryGroups().getFirst().gender()).isEqualTo("FEMALE");
        assertThat(readers.primaryGroups().getFirst().ratio()).isEqualByComparingTo("0.600");
        assertThat(readers.genders()).anySatisfy(group -> {
            assertThat(group.label()).isEqualTo("NONE");
            assertThat(group.count()).isZero();
        });
    }

    @Test
    void preservesTiedPrimaryGroups() {
        stubBook();
        var groups = List.of(
                reader(30, Gender.FEMALE, 3), reader(20, Gender.MALE, 3)
        );
        when(reportRepository.findReaderGroups(10L, ShelfStatus.READ, UserRole.AI))
                .thenReturn(groups);
        assertThat(service.findReport(10L).readerAnalysis().primaryGroups()).hasSize(2);
    }

    @Test
    void rejectsUnknownBookWithoutRunningAggregateQueries() {
        when(bookRepository.findById(10L)).thenReturn(Optional.empty());
        assertThrows(BusinessException.class, () -> service.findReport(10L));
        verifyNoInteractions(reportRepository);
    }

    private void stubBook() {
        Book book = mock(Book.class);
        when(book.getTitle()).thenReturn("테스트 도서");
        when(book.getAuthor()).thenReturn("저자");
        when(bookRepository.findById(10L)).thenReturn(Optional.of(book));
        var aggregate = mock(BookReportRepository.ReviewAggregate.class);
        when(reportRepository.findReviewAggregate(10L, ReviewStatus.PUBLISHED, UserRole.AI))
                .thenReturn(aggregate);
    }

    private BookReportRepository.ReaderGroup reader(int age, Gender gender, long count) {
        var row = mock(BookReportRepository.ReaderGroup.class);
        when(row.getReaderCount()).thenReturn(count);
        when(row.getBirthYear()).thenReturn(
                (short) (LocalDate.now(ZoneId.of("Asia/Seoul")).getYear() - age));
        when(row.getGender()).thenReturn(gender);
        return row;
    }
}
