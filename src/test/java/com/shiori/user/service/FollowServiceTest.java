package com.shiori.user.service;

import com.shiori.global.exception.BusinessException;
import com.shiori.notification.service.NotificationEventService;
import com.shiori.search.entity.SearchDocumentType;
import com.shiori.search.event.SearchIndexTaskRequestedEvent;
import com.shiori.search.service.SearchIndexTaskEnqueueService;
import com.shiori.user.dto.response.FollowResponse;
import com.shiori.user.entity.User;
import com.shiori.user.repository.FollowRepository;
import com.shiori.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    private static final Long FOLLOWER_ID = 1L;
    private static final Long FOLLOWING_ID = 2L;

    @Mock
    private UserRepository userRepository;

    @Mock
    private FollowRepository followRepository;

    @Mock
    private NotificationEventService notificationEventService;

    @Mock
    private SearchIndexTaskEnqueueService searchIndexTaskEnqueueService;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private FollowService followService;

    @Test
    void followsUserAndCreatesNotification() {
        mockActiveUsers();

        when(followRepository.insertIfAbsent(
                FOLLOWER_ID,
                FOLLOWING_ID
        )).thenReturn(1);

        when(userRepository.findFollowerCount(FOLLOWING_ID))
                .thenReturn(Optional.of(4));

        FollowResponse response =
                followService.follow(
                        FOLLOWER_ID,
                        FOLLOWING_ID
                );

        assertTrue(response.isFollowing());
        assertEquals(4, response.followerCount());

        verify(userRepository)
                .incrementFollowingCount(FOLLOWER_ID);
        verify(userRepository)
                .incrementFollowerCount(FOLLOWING_ID);
        verify(notificationEventService)
                .createFollowNotification(
                        FOLLOWING_ID,
                        FOLLOWER_ID
                );

        verifyUserIndexRequested();
    }

    @Test
    void ignoresDuplicateFollow() {
        mockActiveUsers();

        when(followRepository.insertIfAbsent(
                FOLLOWER_ID,
                FOLLOWING_ID
        )).thenReturn(0);

        when(userRepository.findFollowerCount(FOLLOWING_ID))
                .thenReturn(Optional.of(3));

        FollowResponse response =
                followService.follow(
                        FOLLOWER_ID,
                        FOLLOWING_ID
                );

        assertTrue(response.isFollowing());
        assertEquals(3, response.followerCount());

        verify(userRepository, never())
                .incrementFollowingCount(FOLLOWER_ID);
        verify(userRepository, never())
                .incrementFollowerCount(FOLLOWING_ID);
        verifyNoInteractions(
                notificationEventService,
                searchIndexTaskEnqueueService,
                eventPublisher
        );
    }

    @Test
    void unfollowsUser() {
        mockActiveUsers();

        when(followRepository.deleteByUserIds(
                FOLLOWER_ID,
                FOLLOWING_ID
        )).thenReturn(1);

        when(userRepository.findFollowerCount(FOLLOWING_ID))
                .thenReturn(Optional.of(2));

        FollowResponse response =
                followService.unfollow(
                        FOLLOWER_ID,
                        FOLLOWING_ID
                );

        assertFalse(response.isFollowing());
        assertEquals(2, response.followerCount());

        verify(userRepository)
                .decrementFollowingCount(FOLLOWER_ID);
        verify(userRepository)
                .decrementFollowerCount(FOLLOWING_ID);
        verifyNoInteractions(notificationEventService);

        verifyUserIndexRequested();
    }

    @Test
    void ignoresDuplicateUnfollow() {
        mockActiveUsers();

        when(followRepository.deleteByUserIds(
                FOLLOWER_ID,
                FOLLOWING_ID
        )).thenReturn(0);

        when(userRepository.findFollowerCount(FOLLOWING_ID))
                .thenReturn(Optional.of(0));

        FollowResponse response =
                followService.unfollow(
                        FOLLOWER_ID,
                        FOLLOWING_ID
                );

        assertFalse(response.isFollowing());
        assertEquals(0, response.followerCount());

        verify(userRepository, never())
                .decrementFollowingCount(FOLLOWER_ID);
        verify(userRepository, never())
                .decrementFollowerCount(FOLLOWING_ID);
        verifyNoInteractions(
                notificationEventService,
                searchIndexTaskEnqueueService,
                eventPublisher
        );
    }

    @Test
    void rejectsSelfFollow() {
        assertThrows(
                BusinessException.class,
                () -> followService.follow(
                        FOLLOWER_ID,
                        FOLLOWER_ID
                )
        );

        verifyNoInteractions(
                userRepository,
                followRepository,
                notificationEventService,
                searchIndexTaskEnqueueService,
                eventPublisher
        );
    }

    @Test
    void rejectsDeletedUser() {
        User activeUser = mock(User.class);
        User deletedUser = mock(User.class);

        when(deletedUser.getDeletedAt())
                .thenReturn(
                        java.time.OffsetDateTime.now()
                );

        when(userRepository.findAllByIdForUpdate(
                List.of(
                        FOLLOWER_ID,
                        FOLLOWING_ID
                )
        )).thenReturn(
                List.of(
                        activeUser,
                        deletedUser
                )
        );

        assertThrows(
                BusinessException.class,
                () -> followService.follow(
                        FOLLOWER_ID,
                        FOLLOWING_ID
                )
        );

        verifyNoInteractions(
                followRepository,
                notificationEventService,
                searchIndexTaskEnqueueService,
                eventPublisher
        );
    }

    private void mockActiveUsers() {
        User follower = mock(User.class);
        User following = mock(User.class);

        when(userRepository.findAllByIdForUpdate(
                List.of(
                        FOLLOWER_ID,
                        FOLLOWING_ID
                )
        )).thenReturn(
                List.of(
                        follower,
                        following
                )
        );
    }

    private void verifyUserIndexRequested() {
        verify(searchIndexTaskEnqueueService).enqueue(
                SearchDocumentType.USER,
                FOLLOWING_ID
        );

        verify(eventPublisher).publishEvent(
                new SearchIndexTaskRequestedEvent(
                        SearchDocumentType.USER,
                        FOLLOWING_ID
                )
        );
    }
}