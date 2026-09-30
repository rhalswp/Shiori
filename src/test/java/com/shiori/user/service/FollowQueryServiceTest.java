package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.user.dto.response.FollowListResponse;
import com.shiori.user.entity.Follow;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FollowQueryServiceTest {

    private static final Long USER_ID = 1L;
    private static final Long VIEWER_ID = 2L;
    private static final Long LISTED_USER_ID = 3L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FollowRepository followRepository;

    @Mock
    private User targetUser;

    @Mock
    private User listedUser;

    @Mock
    private Follow follow;

    private FollowQueryService followQueryService;

    private Pageable pageable;

    @BeforeEach
    void setUp() {
        followQueryService = new FollowQueryService(
                userRepository,
                followRepository
        );

        pageable = PageRequest.of(0, 20);
    }

    @Test
    void getsFollowersForGuest() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(targetUser));
        when(followRepository.findFollowers(USER_ID, pageable))
                .thenReturn(
                        new PageImpl<>(
                                List.of(follow),
                                pageable,
                                1
                        )
                );
        when(follow.getFollower()).thenReturn(listedUser);
        when(listedUser.getId()).thenReturn(LISTED_USER_ID);
        when(listedUser.getNickname()).thenReturn("reader");
        when(listedUser.getProfileImageUrl())
                .thenReturn("https://example.com/profile.webp");

        FollowListResponse response =
                followQueryService.getFollowers(
                        USER_ID,
                        null,
                        pageable
                );

        assertEquals(1, response.content().size());
        assertEquals(
                LISTED_USER_ID,
                response.content().getFirst().id()
        );
        assertFalse(
                response.content().getFirst().isFollowing()
        );

        verify(followRepository, never())
                .findFollowingIds(
                        org.mockito.ArgumentMatchers.anyLong(),
                        anyList()
                );
    }

    @Test
    void getsFollowingsForViewer() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.of(targetUser));
        when(followRepository.findFollowings(USER_ID, pageable))
                .thenReturn(
                        new PageImpl<>(
                                List.of(follow),
                                pageable,
                                1
                        )
                );
        when(follow.getFollowing()).thenReturn(listedUser);
        when(listedUser.getId()).thenReturn(LISTED_USER_ID);
        when(listedUser.getNickname()).thenReturn("reader");
        when(listedUser.getProfileImageUrl())
                .thenReturn("https://example.com/profile.webp");
        when(followRepository.findFollowingIds(
                VIEWER_ID,
                List.of(LISTED_USER_ID)
        )).thenReturn(List.of(LISTED_USER_ID));

        FollowListResponse response =
                followQueryService.getFollowings(
                        USER_ID,
                        VIEWER_ID,
                        pageable
                );

        assertEquals(1, response.content().size());
        assertTrue(
                response.content().getFirst().isFollowing()
        );
        assertEquals(1L, response.totalElements());
        assertTrue(response.first());
        assertTrue(response.last());
    }

    @Test
    void rejectsMissingUser() {
        when(userRepository.findByIdAndDeletedAtIsNull(USER_ID))
                .thenReturn(Optional.empty());

        assertThrows(
                BusinessException.class,
                () -> followQueryService.getFollowers(
                        USER_ID,
                        VIEWER_ID,
                        pageable
                )
        );

        verify(followRepository, never())
                .findFollowers(USER_ID, pageable);
    }
}