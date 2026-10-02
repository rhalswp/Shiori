package com.shiori.review.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.global.exception.ErrorCode;
import com.shiori.review.dto.response.HashtagResponse;
import com.shiori.review.dto.response.RelatedHashtagsResponse;
import com.shiori.review.entity.Hashtag;
import com.shiori.review.repository.HashtagRepository;
import com.shiori.review.repository.RelatedHashtagRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RelatedHashtagServiceTest {

    @Mock
    private HashtagRepository hashtagRepository;

    @Mock
    private RelatedHashtagRepository relatedRepository;

    private RelatedHashtagService service;

    @BeforeEach
    void setUp() {
        service = new RelatedHashtagService(
                hashtagRepository,
                relatedRepository
        );
    }

    @Test
    void normalizesNameAndReturnsMainAndRelatedTags() {
        Hashtag mainTag = mock(Hashtag.class);
        when(mainTag.getId()).thenReturn(1L);
        when(mainTag.getName()).thenReturn("인생책");

        RelatedHashtagRepository.RelatedTag relatedTag =
                mock(RelatedHashtagRepository.RelatedTag.class);

        when(relatedTag.getId()).thenReturn(2L);
        when(relatedTag.getName()).thenReturn("성장");

        when(hashtagRepository.findByName("인생책"))
                .thenReturn(Optional.of(mainTag));

        when(relatedRepository.findRelated(1L))
                .thenReturn(List.of(relatedTag));

        RelatedHashtagsResponse response =
                service.getRelated("  #인생책  ");

        assertThat(response.mainTag())
                .isEqualTo(new HashtagResponse(1L, "인생책"));

        assertThat(response.relatedTags())
                .containsExactly(new HashtagResponse(2L, "성장"));

        verify(hashtagRepository).findByName("인생책");
        verify(relatedRepository).findRelated(1L);
    }

    @Test
    void returnsEmptyResponseWhenTagDoesNotExist() {
        when(hashtagRepository.findByName("없는태그"))
                .thenReturn(Optional.empty());

        RelatedHashtagsResponse response =
                service.getRelated("없는태그");

        assertThat(response.mainTag()).isNull();
        assertThat(response.relatedTags()).isEmpty();

        verifyNoInteractions(relatedRepository);
    }

    @Test
    void keepsMainTagWhenRelatedTagsAreAbsent() {
        Hashtag mainTag = mock(Hashtag.class);
        when(mainTag.getId()).thenReturn(1L);
        when(mainTag.getName()).thenReturn("인생책");

        when(hashtagRepository.findByName("인생책"))
                .thenReturn(Optional.of(mainTag));

        when(relatedRepository.findRelated(1L))
                .thenReturn(List.of());

        RelatedHashtagsResponse response =
                service.getRelated("인생책");

        assertThat(response.mainTag())
                .isEqualTo(new HashtagResponse(1L, "인생책"));
        assertThat(response.relatedTags()).isEmpty();
    }

    @Test
    void rejectsInvalidNamesBeforeQuerying() {
        String[] invalidNames = {
                null,
                "",
                "   ",
                "#",
                "##인생책",
                "인생#책",
                "가".repeat(51)
        };

        for (String name : invalidNames) {
            assertThatThrownBy(() -> service.getRelated(name))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            exception -> assertThat(
                                    exception.getErrorCode()
                            ).isEqualTo(ErrorCode.INVALID_INPUT)
                    );
        }

        verifyNoInteractions(hashtagRepository, relatedRepository);
    }
}