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

@ExtendWith(MockitoExtension.class)
class RecommendationRefreshServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private UserRecommendationRepository recommendationRepository;
    @Mock private RecommendationRankingService rankingService;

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
                .thenReturn(new RecommendationRankingService.RankingResult(
                        RecommendationStrategy.PREFERENCE,
                        List.of(new RecommendationRankingService.ScoredBook(
                                book, score
                        ))
                ));

        service.refresh(userId);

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
        assertEquals(
                saved.getGeneratedAt().plusDays(7),
                saved.getExpiresAt()
        );
    }

    @Test
    void doesNotReplaceRecommendationsForMissingUser() {
        when(userRepository.findByIdForUpdate(7L))
                .thenReturn(Optional.empty());

        assertThrows(BusinessException.class, () -> service.refresh(7L));

        verifyNoInteractions(rankingService, recommendationRepository);
    }
}