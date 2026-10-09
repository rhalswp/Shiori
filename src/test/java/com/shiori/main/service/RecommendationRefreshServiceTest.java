package com.shiori.main.service;

import com.shiori.book.entity.Book;
import com.shiori.global.exception.BusinessException;
import com.shiori.main.entity.RecommendationStrategy;
import com.shiori.main.entity.UserRecommendation;
import com.shiori.main.repository.UserRecommendationRepository;
import com.shiori.user.entity.User;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import com.shiori.main.repository.RecommendationRefreshRepository;
import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RecommendationRefreshServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserRecommendationRepository recommendationRepository;
    @Mock private RecommendationRankingService rankingService;
    @Mock private RecommendationRefreshRepository refreshRepository;

    @Captor
    private ArgumentCaptor<Iterable<UserRecommendation>> savedCaptor;

    @InjectMocks
    private RecommendationRefreshService service;

    @Test
    void replacesRecommendationsWithSevenDayExpiry() {
        Long userId = 7L;
        User user = mock(User.class);
        Book book = mock(Book.class);
        BigDecimal score = new BigDecimal("0.7500");

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(user));
        when(rankingService.rankTop10(userId))
                .thenReturn(Optional.of(
                        new RecommendationRankingService.RankingResult(
                                RecommendationStrategy.PREFERENCE,
                                List.of(new RecommendationRankingService.ScoredBook(
                                        book, score, List.of("사용자 장르 프로필과 일치합니다.")
                                ))
                        )
                ));

        when(refreshRepository.renew(userId, "token")).thenReturn(true);
        service.refresh(userId, "token", Optional.empty());

        InOrder order = inOrder(
                userRepository, rankingService, recommendationRepository
        );
        order.verify(userRepository).findByIdForUpdate(userId);
        order.verify(rankingService).rankTop10(userId);
        order.verify(recommendationRepository).deleteByUserId(userId);
        order.verify(recommendationRepository)
                .saveAll(savedCaptor.capture());

        UserRecommendation saved = savedCaptor.getValue().iterator().next();
        assertSame(user, saved.getUser());
        assertSame(book, saved.getBook());
        assertEquals(score, saved.getScore());
        assertEquals(RecommendationStrategy.PREFERENCE, saved.getStrategy());
        assertEquals("회원님 취향에 맞는 도서예요.", saved.getReason());
        assertEquals(
                saved.getGeneratedAt().plusDays(7),
                saved.getExpiresAt()
        );
    }

    @Test
    void doesNotReplaceRecommendationsForMissingUser() {
        when(userRepository.findByIdForUpdate(7L))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class,
                () -> service.refresh(7L, "token", Optional.empty()));

        verifyNoInteractions(rankingService, recommendationRepository);
    }

    @Test
    void removesCachedRecommendationsWhenPreferencesAreMissing() {
        Long userId = 7L;

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(rankingService.rankTop10(userId))
                .thenReturn(Optional.empty());

        when(refreshRepository.renew(userId, "token")).thenReturn(true);
        service.refresh(userId, "token", Optional.empty());

        verify(recommendationRepository).deleteByUserId(userId);
        verify(recommendationRepository, never()).saveAll(any());
    }

    @Test
    void skipsRankingWhenLockOwnershipIsLost() {
        Long userId = 7L;

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(refreshRepository.renew(userId, "token"))
                .thenReturn(false);

        assertThrows(
                IllegalStateException.class,
                () -> service.refresh(
                        userId, "token", Optional.of("version-1")
                )
        );

        verifyNoInteractions(rankingService, recommendationRepository);
    }

    @Test
    void skipsRankingWhenPreferenceVersionChanged() {
        Long userId = 7L;

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(refreshRepository.renew(userId, "token"))
                .thenReturn(true);
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(Optional.of("version-2"));

        assertThrows(
                IllegalStateException.class,
                () -> service.refresh(
                        userId, "token", Optional.of("version-1")
                )
        );

        verifyNoInteractions(rankingService, recommendationRepository);
    }

    @Test
    void doesNotReplaceRecommendationsWhenPreferencesChangeDuringRanking() {
        Long userId = 7L;

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(refreshRepository.renew(userId, "token"))
                .thenReturn(true);
        when(refreshRepository.findRefreshVersion(userId))
                .thenReturn(
                        Optional.of("version-1"),
                        Optional.of("version-2")
                );
        when(rankingService.rankTop10(userId))
                .thenReturn(Optional.of(
                        new RecommendationRankingService.RankingResult(
                                RecommendationStrategy.PREFERENCE,
                                List.of()
                        )
                ));

        assertThrows(
                IllegalStateException.class,
                () -> service.refresh(
                        userId, "token", Optional.of("version-1")
                )
        );

        verify(rankingService).rankTop10(userId);
        verifyNoInteractions(recommendationRepository);
    }

    @Test
    void returnsOnlyTopBookWithSelectionEvidenceAndSavedGenerationTime() {
        Long userId = 7L;
        User user = mock(User.class);
        Book firstBook = mock(Book.class);
        Book secondBook = mock(Book.class);

        List<String> firstEvidence =
                List.of("사용자 장르 프로필과 일치합니다.");

        when(firstBook.getId()).thenReturn(12L);
        when(firstBook.getTitle()).thenReturn("데미안");
        when(firstBook.getAuthor()).thenReturn("헤르만 헤세");

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(user));
        when(refreshRepository.renew(userId, "token"))
                .thenReturn(true);
        when(rankingService.rankTop10(userId))
                .thenReturn(Optional.of(
                        new RecommendationRankingService.RankingResult(
                                RecommendationStrategy.PREFERENCE,
                                List.of(
                                        new RecommendationRankingService.ScoredBook(
                                                firstBook,
                                                new BigDecimal("0.8500"),
                                                firstEvidence
                                        ),
                                        new RecommendationRankingService.ScoredBook(
                                                secondBook,
                                                new BigDecimal("0.7000"),
                                                List.of("등록된 리뷰 수는 2건입니다.")
                                        )
                                )
                        )
                ));

        var target = service.refresh(
                userId,
                "token",
                Optional.empty()
        ).orElseThrow();

        verify(recommendationRepository)
                .saveAll(savedCaptor.capture());

        Iterable<UserRecommendation> saved = savedCaptor.getValue();
        UserRecommendation firstSaved = saved.iterator().next();

        assertThat(saved).hasSize(2);
        assertThat(target.userId()).isEqualTo(userId);
        assertThat(target.bookId()).isEqualTo(12L);
        assertThat(target.bookTitle()).isEqualTo("데미안");
        assertThat(target.bookAuthor()).isEqualTo("헤르만 헤세");
        assertThat(target.evidence())
                .containsExactlyElementsOf(firstEvidence);

        assertThat(firstSaved.getBook()).isSameAs(firstBook);
        assertThat(target.generatedAt())
                .isEqualTo(firstSaved.getGeneratedAt());
        assertThat(firstSaved.getExpiresAt())
                .isEqualTo(target.generatedAt().plusDays(7));

        assertThat(saved).allSatisfy(recommendation ->
                assertThat(recommendation.getReason())
                        .isEqualTo(UserRecommendation.DEFAULT_REASON)
        );
    }

    @Test
    void returnsNoReasonTargetWhenRankedCandidatesAreEmpty() {
        Long userId = 7L;

        when(userRepository.findByIdForUpdate(userId))
                .thenReturn(Optional.of(mock(User.class)));
        when(refreshRepository.renew(userId, "token"))
                .thenReturn(true);
        when(rankingService.rankTop10(userId))
                .thenReturn(Optional.of(
                        new RecommendationRankingService.RankingResult(
                                RecommendationStrategy.PREFERENCE,
                                List.of()
                        )
                ));

        assertThat(service.refresh(
                userId,
                "token",
                Optional.empty()
        )).isEmpty();

        verify(recommendationRepository).deleteByUserId(userId);
        verify(recommendationRepository, never()).saveAll(any());
    }
}
